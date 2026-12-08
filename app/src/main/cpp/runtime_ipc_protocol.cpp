#include "runtime_ipc_protocol.h"

namespace smp::ipc {

namespace {
bool isKnownMessage(std::uint16_t raw) noexcept {
    return raw >= static_cast<std::uint16_t>(MessageType::Hello) &&
           raw <= static_cast<std::uint16_t>(MessageType::Error);
}
}

bool validateHeader(const PacketHeaderV1& header, std::size_t received_payload_size,
                    std::size_t received_descriptor_count) noexcept {
    if (header.magic != kMagic || header.version != kVersion) return false;
    if (!isKnownMessage(header.message_type)) return false;
    if (header.payload_size > kMaxPayloadBytes) return false;
    if (header.payload_size != received_payload_size) return false;
    if (header.descriptor_count > kMaxDescriptors) return false;
    if (header.descriptor_count != received_descriptor_count) return false;
    return true;
}

} // namespace smp::ipc