#pragma once

#include "runtime_ipc_protocol.h"

#include <cstddef>
#include <cstdint>

namespace smp::ipc {

// Transport requires a SOCK_SEQPACKET socket so each header, payload, and
// SCM_RIGHTS control message is received as one atomic packet.
enum class TransportResult : std::int32_t {
    Ok = 0,
    InvalidArgument = -1,
    SystemError = -2,
    Truncated = -3,
    InvalidPacket = -4,
    BufferTooSmall = -5
};

TransportResult sendPacket(int socket_fd, const PacketHeaderV1& header,
                           const void* payload, std::size_t payload_size,
                           const int* descriptors,
                           std::size_t descriptor_count) noexcept;

// On success, ownership of returned descriptors transfers to the caller.
// On every failure, any descriptors received from the peer are closed.
TransportResult receivePacket(int socket_fd, PacketHeaderV1* out_header,
                              void* payload_buffer, std::size_t payload_capacity,
                              std::size_t* out_payload_size,
                              int* out_descriptors, std::size_t descriptor_capacity,
                              std::size_t* out_descriptor_count) noexcept;

} // namespace smp::ipc
