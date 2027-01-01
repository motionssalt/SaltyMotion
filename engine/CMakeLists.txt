cmake_minimum_required(VERSION 3.22)
project(saltyengine CXX)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Every file in effects/ registers itself; an OBJECT library keeps those registrations linked.
file(GLOB SALTY_EFFECTS CONFIGURE_DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/effects/*.cpp)
add_library(saltyengine OBJECT src/project.cpp src/renderer.cpp src/effect_registry.cpp ${SALTY_EFFECTS})
set_target_properties(saltyengine PROPERTIES POSITION_INDEPENDENT_CODE ON)
target_include_directories(saltyengine PUBLIC include PRIVATE third_party)
target_compile_options(saltyengine PRIVATE -Wall -Wextra -ffp-contract=off)
