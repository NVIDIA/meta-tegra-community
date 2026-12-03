if(NOT TARGET nvtx3-c)
  add_library(nvtx3-c INTERFACE IMPORTED GLOBAL)
  set_target_properties(nvtx3-c PROPERTIES
    INTERFACE_INCLUDE_DIRECTORIES "${NVTX3_INCLUDE_DIR}"
  )
  add_library(nvtx3::nvtx3-c ALIAS nvtx3-c)

  add_library(nvtx3-cpp INTERFACE IMPORTED GLOBAL)
  set_target_properties(nvtx3-cpp PROPERTIES
    INTERFACE_LINK_LIBRARIES nvtx3-c
  )
  add_library(nvtx3::nvtx3-cpp ALIAS nvtx3-cpp)
endif()
