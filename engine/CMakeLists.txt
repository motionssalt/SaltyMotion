cmake_minimum_required(VERSION 3.22)
project(saltyengine CXX)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# The font for text layers is compiled in, so phone and Linux draw the same glyphs.
set(FONT_H ${CMAKE_CURRENT_BINARY_DIR}/gen/font_data.h)
add_custom_command(OUTPUT ${FONT_H}
    COMMAND ${CMAKE_COMMAND} -DIN=${CMAKE_CURRENT_SOURCE_DIR}/assets/font.ttf -DOUT=${FONT_H} -P ${CMAKE_CURRENT_SOURCE_DIR}/assets/bin2h.cmake
    DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/assets/font.ttf ${CMAKE_CURRENT_SOURCE_DIR}/assets/bin2h.cmake)

# Every file in effects/ registers itself; an OBJECT library keeps those registrations linked.
file(GLOB SALTY_EFFECTS CONFIGURE_DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/effects/*.cpp)
add_library(saltyengine OBJECT src/project.cpp src/renderer.cpp src/effect_registry.cpp src/text.cpp ${FONT_H} ${SALTY_EFFECTS})
set_target_properties(saltyengine PROPERTIES POSITION_INDEPENDENT_CODE ON)
target_include_directories(saltyengine PUBLIC include PRIVATE third_party ${CMAKE_CURRENT_BINARY_DIR}/gen)
target_compile_options(saltyengine PRIVATE -Wall -Wextra -ffp-contract=off)
