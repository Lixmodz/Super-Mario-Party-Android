cmake_minimum_required(VERSION 3.22.1)
project(smp_native)

# Optional upstream NSP/XCI -> .nup importer. CI supplies a pinned Nube-native checkout.
if(NUBE_NATIVE_ROOT AND EXISTS "${NUBE_NATIVE_ROOT}/dm/peanuts/import/CMakeLists.txt")
    add_subdirectory(${NUBE_NATIVE_ROOT}/dm/peanuts/import ${CMAKE_CURRENT_BINARY_DIR}/nximport)
    target_sources(nximport PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/nubecita_nup_verify_jni.c)
else()
    message(WARNING "NUBE_NATIVE_ROOT is unset; NSP/XCI package importer will not be built.")
endif()

add_library(smp_native SHARED native_bridge.cpp runtime_loader.cpp runtime_launch.cpp runtime_ipc_protocol.cpp runtime_ipc_transport.cpp runtime_host_adapter.cpp)

find_library(log-lib log)
find_library(vulkan-lib vulkan)
find_library(android-lib android)
find_library(dl-lib dl)
target_link_libraries(smp_native ${log-lib} ${vulkan-lib} ${android-lib} ${dl-lib})
