cmake_minimum_required(VERSION 3.22.1)
project(smp_native)

add_library(smp_native SHARED native_bridge.cpp)

find_library(log-lib log)
target_link_libraries(smp_native ${log-lib})
