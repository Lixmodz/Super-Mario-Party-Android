cmake_minimum_required(VERSION 3.22.1)
project(smp_native)

add_library(smp_native SHARED native_bridge.cpp runtime_loader.cpp runtime_launch.cpp runtime_ipc_protocol.cpp runtime_ipc_transport.cpp runtime_host_adapter.cpp)

find_library(log-lib log)
find_library(vulkan-lib vulkan)
find_library(android-lib android)
find_library(dl-lib dl)
target_link_libraries(smp_native ${log-lib} ${vulkan-lib} ${android-lib} ${dl-lib})
