cmake_minimum_required(VERSION 3.22)
project(fadeloader LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(fadeloader SHARED src/loader.cpp)
target_link_libraries(fadeloader PRIVATE android log dl)
