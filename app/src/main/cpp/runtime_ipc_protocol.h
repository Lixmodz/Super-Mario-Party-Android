#pragma once

#include <cstddef>
#include <cstdint>

// Wire-level contract for the future frontend/backend local socket protocol.
// Never place process-local pointers, JNI references, or ANativeWindow* values
// in these messages. File descriptors travel separately with SCM_RIGHTS.
namespace smp::ipc {

constexpr std::uint32_t kMagic = 0x49504D53u; // 'SMPI' in little-endian byte order
constexpr std::uint16_t kVersion = 1;
constexpr std::uint32_t kMaxPayloadBytes = 1024u * 1024u;
constexpr std::uint32_t kMaxDescriptors = 4;

enum class MessageType : std::uint16_t {
    Hello = 1,
    StartSession = 2,
    StopSession = 3,
    QueryStatus = 4,
    Status = 5,
    LogLine = 6,
    InputEvent = 7,
    AudioState = 8,
    SurfaceState = 9,
    Shutdown = 10,
    Error = 11
};

struct PacketHeaderV1 {
    std::uint32_t magic;
    std::uint16_t version;
    std::uint16_t message_type;
    std::uint32_t payload_size;
    std::uint32_t request_id;
    std::uint32_t descriptor_count;
};

struct StartSessionPayloadV1 {
    std::uint64_t document_size;
    std::uint32_t launch_flags;
    std::uint32_t reserved;
};

struct StatusPayloadV1 {
    std::int32_t state;
    std::int32_t result;
    std::uint32_t progress_permille;
    std::uint32_t reserved;
};

static_assert(sizeof(PacketHeaderV1) == 20, "IPC header layout must remain stable");
static_assert(sizeof(StartSessionPayloadV1) == 16, "Start payload layout must remain stable");
static_assert(sizeof(StatusPayloadV1) == 16, "Status payload layout must remain stable");

bool validateHeader(const PacketHeaderV1& header, std::size_t received_payload_size,
                    std::size_t received_descriptor_count) noexcept;

} // namespace smp::ipc