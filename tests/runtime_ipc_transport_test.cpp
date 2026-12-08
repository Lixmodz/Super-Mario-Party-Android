#include "runtime_ipc_transport.h"

#include <cassert>
#include <cstring>
#include <sys/socket.h>
#include <unistd.h>

using namespace smp::ipc;

int main() {
    int sockets[2] = {-1, -1};
    assert(socketpair(AF_UNIX, SOCK_SEQPACKET | SOCK_CLOEXEC, 0, sockets) == 0);

    int pipe_fds[2] = {-1, -1};
    assert(pipe(pipe_fds) == 0);

    const char payload[] = "NSP descriptor transport smoke test";
    PacketHeaderV1 sent{};
    sent.magic = kMagic;
    sent.version = kVersion;
    sent.message_type = static_cast<std::uint16_t>(MessageType::StartSession);
    sent.payload_size = sizeof(payload);
    sent.request_id = 42;
    sent.descriptor_count = 1;

    assert(sendPacket(sockets[0], sent, payload, sizeof(payload), &pipe_fds[0], 1) ==
           TransportResult::Ok);

    PacketHeaderV1 received{};
    char received_payload[128]{};
    std::size_t payload_size = 0;
    int received_fds[2] = {-1, -1};
    std::size_t descriptor_count = 0;
    assert(receivePacket(sockets[1], &received, received_payload, sizeof(received_payload),
                         &payload_size, received_fds, 2, &descriptor_count) ==
           TransportResult::Ok);

    assert(received.request_id == 42);
    assert(payload_size == sizeof(payload));
    assert(std::memcmp(payload, received_payload, sizeof(payload)) == 0);
    assert(descriptor_count == 1);
    assert(received_fds[0] >= 0);

    const char marker = 'X';
    assert(write(pipe_fds[1], &marker, 1) == 1);
    char read_back = 0;
    assert(read(received_fds[0], &read_back, 1) == 1);
    assert(read_back == marker);

    PacketHeaderV1 invalid = sent;
    invalid.magic = 0;
    assert(sendPacket(sockets[0], invalid, payload, sizeof(payload), &pipe_fds[0], 1) ==
           TransportResult::InvalidArgument);

    close(received_fds[0]);
    close(pipe_fds[0]);
    close(pipe_fds[1]);
    close(sockets[0]);
    close(sockets[1]);
    return 0;
}
