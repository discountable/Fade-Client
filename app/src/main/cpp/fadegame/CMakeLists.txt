cmake_minimum_required(VERSION 3.22)
project(fadegame LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(shadowhook REQUIRED CONFIG)

add_library(fadegame SHARED src/fps.cpp)
target_link_libraries(fadegame PRIVATE shadowhook::shadowhook android log)
