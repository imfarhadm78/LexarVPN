cmake_minimum_required(VERSION 3.22.1)
project("lexarvpn" LANGUAGES CXX)

add_library(
    lexarvpn-native
    SHARED
    native_crypto.cpp
    jni_bridge.cpp
)

find_package(OpenSSL REQUIRED)

target_include_directories(
    lexarvpn-native
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

target_link_libraries(
    lexarvpn-native
    PRIVATE
    OpenSSL::Crypto
    android
    log
)

set_target_properties(
    lexarvpn-native
    PROPERTIES
    CXX_STANDARD 17
    CXX_STANDARD_REQUIRED ON
)
