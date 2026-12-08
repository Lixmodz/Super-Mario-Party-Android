#include "runtime_ipc_transport.h"

#include <cerrno>
#include <cstring>
#include <fcntl.h>
#include <sys/socket.h>
#include <sys/uio.h>
#include <unistd.h>

namespace smp::ipc {
namespace {

void closeReceived(int* descriptors, std::size_t count) noexcept {
    for (std::size_t i = 0; i < count; ++i) {
        if (descriptors[i] >= 0) close(descriptors[i]);
        descriptors[i] = -1;
    }
}

bool validSocket(int fd) noexcept {
    int type = 0;
    socklen_t length = sizeof(type);
    return fd >= 0 && getsockopt(fd, SOL_SOCKET, SO_TYPE, &type, &length) == 0 &&
           type == SOCK_SEQPACKET;
}

} // namespace

TransportResult sendPacket(int socket_fd, const PacketHeaderV1& header,
                           const void* payload, std::size_t payload_size,
                           const int* descriptors,
                           std::size_t descriptor_count) noexcept {
    if (!validSocket(socket_fd) || payload_size > kMaxPayloadBytes ||
        payload_size != header.payload_size || descriptor_count > kMaxDescriptors ||
        descriptor_count != header.descriptor_count ||
        (payload_size != 0 && payload == nullptr) ||
        (descriptor_count != 0 && descriptors == nullptr) ||
        !validateHeader(header, payload_size, descriptor_count)) {
        return TransportResult::InvalidArgument;
    }

    for (std::size_t i = 0; i < descriptor_count; ++i) {
        if (descriptors[i] < 0 || fcntl(descriptors[i], F_GETFD) < 0) {
            return TransportResult::InvalidArgument;
        }
    }

    iovec vectors[2]{};
    vectors[0].iov_base = const_cast<PacketHeaderV1*>(&header);
    vectors[0].iov_len = sizeof(header);
    vectors[1].iov_base = const_cast<void*>(payload);
    vectors[1].iov_len = payload_size;

    alignas(cmsghdr) unsigned char control[CMSG_SPACE(sizeof(int) * kMaxDescriptors)]{};
    msghdr message{};
    message.msg_iov = vectors;
    message.msg_iovlen = payload_size == 0 ? 1 : 2;
    if (descriptor_count != 0) {
        message.msg_control = control;
        message.msg_controllen = CMSG_SPACE(sizeof(int) * descriptor_count);
        cmsghdr* cmsg = CMSG_FIRSTHDR(&message);
        cmsg->cmsg_level = SOL_SOCKET;
        cmsg->cmsg_type = SCM_RIGHTS;
        cmsg->cmsg_len = CMSG_LEN(sizeof(int) * descriptor_count);
        std::memcpy(CMSG_DATA(cmsg), descriptors, sizeof(int) * descriptor_count);
    }

    ssize_t sent;
    do {
        sent = sendmsg(socket_fd, &message, MSG_NOSIGNAL);
    } while (sent < 0 && errno == EINTR);

    const std::size_t expected = sizeof(header) + payload_size;
    return sent == static_cast<ssize_t>(expected)
               ? TransportResult::Ok
               : TransportResult::SystemError;
}

TransportResult receivePacket(int socket_fd, PacketHeaderV1* out_header,
                              void* payload_buffer, std::size_t payload_capacity,
                              std::size_t* out_payload_size,
                              int* out_descriptors, std::size_t descriptor_capacity,
                              std::size_t* out_descriptor_count) noexcept {
    if (!validSocket(socket_fd) || out_header == nullptr || out_payload_size == nullptr ||
        out_descriptor_count == nullptr ||
        (payload_capacity != 0 && payload_buffer == nullptr) ||
        (descriptor_capacity != 0 && out_descriptors == nullptr) ||
        descriptor_capacity > kMaxDescriptors) {
        return TransportResult::InvalidArgument;
    }

    *out_payload_size = 0;
    *out_descriptor_count = 0;
    for (std::size_t i = 0; i < descriptor_capacity; ++i) out_descriptors[i] = -1;

    iovec vectors[2]{};
    vectors[0].iov_base = out_header;
    vectors[0].iov_len = sizeof(*out_header);
    vectors[1].iov_base = payload_buffer;
    vectors[1].iov_len = payload_capacity;

    alignas(cmsghdr) unsigned char control[CMSG_SPACE(sizeof(int) * kMaxDescriptors)]{};
    msghdr message{};
    message.msg_iov = vectors;
    message.msg_iovlen = payload_capacity == 0 ? 1 : 2;
    message.msg_control = control;
    message.msg_controllen = sizeof(control);

    ssize_t received;
    do {
        received = recvmsg(socket_fd, &message, MSG_CMSG_CLOEXEC);
    } while (received < 0 && errno == EINTR);
    if (received < 0) return TransportResult::SystemError;
    if (received == 0) return TransportResult::SystemError;

    int received_fds[kMaxDescriptors]{-1, -1, -1, -1};
    std::size_t fd_count = 0;
    bool malformed_control = (message.msg_flags & MSG_CTRUNC) != 0;
    for (cmsghdr* cmsg = CMSG_FIRSTHDR(&message); cmsg != nullptr;
         cmsg = CMSG_NXTHDR(&message, cmsg)) {
        if (cmsg->cmsg_level != SOL_SOCKET || cmsg->cmsg_type != SCM_RIGHTS ||
            cmsg->cmsg_len < CMSG_LEN(0)) {
            malformed_control = true;
            continue;
        }
        const std::size_t bytes = cmsg->cmsg_len - CMSG_LEN(0);
        if (bytes % sizeof(int) != 0) {
            malformed_control = true;
            continue;
        }
        const std::size_t count = bytes / sizeof(int);
        const int* incoming = reinterpret_cast<const int*>(CMSG_DATA(cmsg));
        for (std::size_t i = 0; i < count; ++i) {
            if (fd_count < kMaxDescriptors) received_fds[fd_count++] = incoming[i];
            else {
                close(incoming[i]);
                malformed_control = true;
            }
        }
    }

    const bool packet_truncated = (message.msg_flags & MSG_TRUNC) != 0 ||
        received < static_cast<ssize_t>(sizeof(*out_header));
    const std::size_t payload_size = packet_truncated
        ? 0 : static_cast<std::size_t>(received) - sizeof(*out_header);

    if (packet_truncated || malformed_control) {
        closeReceived(received_fds, fd_count);
        return TransportResult::Truncated;
    }
    if (payload_size > payload_capacity) {
        closeReceived(received_fds, fd_count);
        return TransportResult::BufferTooSmall;
    }
    if (fd_count > descriptor_capacity ||
        !validateHeader(*out_header, payload_size, fd_count)) {
        closeReceived(received_fds, fd_count);
        return TransportResult::InvalidPacket;
    }

    for (std::size_t i = 0; i < fd_count; ++i) out_descriptors[i] = received_fds[i];
    *out_payload_size = payload_size;
    *out_descriptor_count = fd_count;
    return TransportResult::Ok;
}

} // namespace smp::ipc
