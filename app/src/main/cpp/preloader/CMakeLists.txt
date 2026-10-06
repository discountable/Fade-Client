cmake_minimum_required(VERSION 3.22)
project(preloader LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(preloader STATIC
    src/pl/Preloader.cpp
)

target_include_directories(preloader
    PUBLIC
    src
)

target_link_libraries(preloader
    PUBLIC
    log
)
