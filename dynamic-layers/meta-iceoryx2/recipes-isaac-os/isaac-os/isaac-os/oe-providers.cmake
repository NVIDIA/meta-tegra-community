include_guard(GLOBAL)

find_package(CCCL REQUIRED CONFIG)
find_package(zstd REQUIRED CONFIG)

if(ISAAC_BUILD_TESTS)
  find_package(GTest REQUIRED CONFIG)
endif()

add_executable(flatbuffers::flatc IMPORTED GLOBAL)
set_target_properties(flatbuffers::flatc PROPERTIES
  IMPORTED_LOCATION "${FLATC_EXECUTABLE}"
)

# Share the camera libraries with the image's Holoscan camera package.
find_package(Holoscan 5.0 REQUIRED CONFIG)
find_package(holoscan-camera 1.0 REQUIRED CONFIG)
