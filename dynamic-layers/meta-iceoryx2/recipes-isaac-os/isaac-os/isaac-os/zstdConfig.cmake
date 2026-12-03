# OE's zstd recipe installs pkg-config metadata, but MCAP requires this CMake target.
if(NOT TARGET zstd::libzstd_static)
  find_path(ZSTD_INCLUDE_DIR NAMES zstd.h REQUIRED)
  find_library(ZSTD_STATIC_LIBRARY NAMES libzstd.a REQUIRED)
  add_library(zstd::libzstd_static STATIC IMPORTED GLOBAL)
  set_target_properties(zstd::libzstd_static PROPERTIES
    IMPORTED_LOCATION "${ZSTD_STATIC_LIBRARY}"
    INTERFACE_INCLUDE_DIRECTORIES "${ZSTD_INCLUDE_DIR}"
  )
endif()
