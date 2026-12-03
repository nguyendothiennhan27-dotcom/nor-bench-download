cmake_minimum_required(VERSION 3.22.1)
project(norcore CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(norcore SHARED norcore.cpp)
target_compile_options(norcore PRIVATE -O2 -Wall -fvisibility=hidden)
# Máy dùng trang nhớ 16 KB (Android 15 trở lên) cần căn lề này.
target_link_options(norcore PRIVATE -Wl,-z,max-page-size=16384)
