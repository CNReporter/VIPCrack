cmake_minimum_required(VERSION 3.22.1)

project("yunguakacrack" LANGUAGES C CXX ASM)

add_library(yunguakacrack SHARED
        yunguakacrack.cpp
        rx_relay.S)

target_compile_features(yunguakacrack PRIVATE cxx_std_17)

target_compile_options(yunguakacrack PRIVATE
        -O2
        -fno-exceptions
        -fno-rtti
        -fvisibility=hidden
        -Wall
        -Wextra)

# Keep the bootstrap symbols needed by the inline trampoline private to this
# shared object. Java only calls System.loadLibrary; the constructor starts
# the worker thread, so no JNI entry point is exported.
target_link_options(yunguakacrack PRIVATE -Wl,--exclude-libs,ALL)

# __android_log_print and dl_iterate_phdr.
target_link_libraries(yunguakacrack PRIVATE log dl)
