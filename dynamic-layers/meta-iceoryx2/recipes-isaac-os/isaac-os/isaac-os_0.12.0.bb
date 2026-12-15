SUMMARY = "NVIDIA Isaac OS"
PV = "0.12.0~rc4"
HOMEPAGE = "https://developer.nvidia.com/isaac"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE.txt;md5=c6b67b7f728047a0fdcffa59fb9a549c"

COMPATIBLE_MACHINE = "(tegra)"

inherit cmake cuda python3native features_check l4t_version ptest

FILESEXTRAPATHS:prepend := "${THISDIR}/isaac-os:${THISDIR}/../../recipes-holoscan/holoscan-sdk/holoscan-sdk:"

DEPENDS += "holoscan-sdk holoscan-camera cli11 cpm-cmake flatbuffers flatbuffers-native iceoryx2-cxx jetson-sipl-api libeigen libevdev lz4 nlohmann-json tegra-libraries-video-codec ucx ucxx zstd"

# foxglove-sdk.cmake runs patchelf at configure time to fix the SONAME on the
# prebuilt libfoxglove.so.
DEPENDS += "patchelf-native"
DEPENDS += "${@bb.utils.contains('DISTRO_FEATURES', 'ptest', 'googletest', '', d)}"

# Supply GITLAB_API_TOKEN in private local.conf or via BitBake's environment
# passthrough. The token needs read_repository access to isaac-os-staging.
SRC_URI = " \
    git://gitlab-master.nvidia.com/isaac-applications-deployment/isaac-os-staging.git;protocol=https;nobranch=1;tag=public/v0.12-rc4;user=__token__:${GITLAB_API_TOKEN} \
    git://github.com/nvidia-holoscan/holohub.git;protocol=https;nobranch=1;tag=holoscan-sdk-4.6.0;name=holohub;destsuffix=${BP}/holohub \
    file://0001-Use-OE-provided-MatX.patch \
    file://0002-Find-downloaded-cuVSLAM-outside-the-sysroot.patch \
    file://0003-Find-downloaded-Video-Codec-SDK-outside-the-sysroot.patch \
    file://0004-Inherit-the-configured-CUDA-architectures.patch \
    file://0005-Use-packaged-UCXX.patch \
    file://0007-Include-standard-types-before-cuVSLAM.patch \
    file://0010-Use-BitBake-fetched-resources-offline.patch \
    file://0011-Make-installed-test-data-paths-configurable.patch \
    file://0012-Include-cstdint-in-MCAP-types.patch \
    file://0013-tests-Skip-Git-backed-provenance-fixtures.patch \
    file://run-ptest \
    file://gen-ctest-manifest.py \
    file://ctest-replay.py \
    file://nvtx3Config.cmake \
    file://nvtx3ConfigVersion.cmake \
    file://oe-providers.cmake \
    file://zstdConfig.cmake \
"
# public/v0.12-rc4
SRCREV = "8a228c5cc01cd0557af39145791b386c4f8401d0"
SRCREV_holohub = "fd24acef2b0ba64a66811708ab86d3a858a92412"
SRCREV_FORMAT = "default_holohub"

require isaac-os-sources.inc

isaac_patch_dependencies() {
    # CPM's local-source override skips PATCH_COMMAND. Apply the same upstream
    # compatibility patches here; reverse checks make repeated patch tasks safe.
    git -C ${ISAAC_DEPS_PATH}/ftservo_sdk apply --check --reverse \
        ${S}/third_party/ftservo/bounded-serial-read.patch || \
        git -C ${ISAAC_DEPS_PATH}/ftservo_sdk apply ${S}/third_party/ftservo/bounded-serial-read.patch
    git -C ${ISAAC_DEPS_PATH}/unitree_sdk2 apply --check --reverse \
        ${S}/third_party/unitree-sdk2/cxx20-template-id-destructor.patch || \
        git -C ${ISAAC_DEPS_PATH}/unitree_sdk2 apply ${S}/third_party/unitree-sdk2/cxx20-template-id-destructor.patch
    git -C ${ISAAC_DEPS_PATH}/mcap_builder apply --check --reverse \
        ${S}/third_party/mcap_builder/use_libzstd_static_target.patch \
        ${S}/third_party/mcap_builder/switch_mcap_dependency_download_to_git_clone.patch || \
        git -C ${ISAAC_DEPS_PATH}/mcap_builder apply \
            ${S}/third_party/mcap_builder/use_libzstd_static_target.patch \
            ${S}/third_party/mcap_builder/switch_mcap_dependency_download_to_git_clone.patch
}
do_patch[postfuncs] += "isaac_patch_dependencies"

# Some CPM-fetched third-party projects (e.g. ftservo_sdk) still declare
# cmake_minimum_required(VERSION <3.5), which CMake 4.x rejects outright.
# Allow them to configure under the deprecated-but-supported policy floor.
EXTRA_OECMAKE:append = " \
    -DCMAKE_POLICY_VERSION_MINIMUM=3.5 \
"

ISAAC_INSTALL_PATH = "/opt/nvidia/isaac-os"

# Resolve private recording libraries at link time without embedding build paths.
LDFLAGS:append = " \
    -Wl,-rpath-link,${B}/modules/robotics/isaac_os/image_schema \
    -Wl,-rpath-link,${B}/modules/robotics/isaac_os/nv_video_decoder \
    -Wl,-rpath-link,${B}/modules/robotics/isaac_os/nv_video_encoder \
"

EXTRA_OECMAKE:append = " \
    -DCMAKE_INSTALL_PREFIX=${ISAAC_INSTALL_PATH} \
    -DCPM_CMAKE_FILE=${RECIPE_SYSROOT}${datadir}/cpm/CPM_0.42.0.cmake \
    -DCPM_LOCAL_PACKAGES_ONLY=ON \
    -DCPM_unitree_sdk2_SOURCE=${ISAAC_DEPS_PATH}/unitree_sdk2 \
    -DCPM_ftservo_sdk_SOURCE=${ISAAC_DEPS_PATH}/ftservo_sdk \
    -DCPM_mcap_builder_SOURCE=${ISAAC_DEPS_PATH}/mcap_builder \
    -DFETCHCONTENT_SOURCE_DIR_MCAP=${ISAAC_DEPS_PATH}/mcap \
    -DCPM_foxglove-sdk_SOURCE=${ISAAC_DEPS_PATH}/foxglove-sdk/foxglove \
    -DNVC_SDK_ROOT=${ISAAC_DEPS_PATH}/nv_video_codec_sdk/opt/nvidia/video-codec-sdk/13.0.37 \
    -DISAAC_RESOURCE_SOURCE_DIR=${UNPACKDIR}/isaac-resources \
    -DHOLOHUB_CMAKE_PATH=${S}/holohub/cmake \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_CUDA_ARCHITECTURES=${OECMAKE_CUDA_ARCHITECTURES} \
    -DHOLOHUB_BUILD_PYTHON=OFF \
    -DHOLOHUB_BUILD_CPP=ON \
    -DISAAC_BUILD_TESTS=${@bb.utils.contains('DISTRO_FEATURES', 'ptest', 'ON', 'OFF', d)} \
    -DISAAC_TEST_DATA_ROOT=${PTEST_PATH}/source \
    -DISAAC_BUILD_SIPL=ON \
    -DAPP_cuvslam_vb1940=ON \
    -DAPP_gr00t_n1_7_wbc_g1=ON \
    -DAPP_mcap_logger_reference=ON \
    -DAPP_mock_build=ON \
    -DAPP_robot_control_benchmark=ON \
    -DAPP_ros2_bridge_reference=OFF \
    -DAPP_sipl_camera=ON \
    -DAPP_so101_reach=ON \
    -DAPP_so101_sinus_motion=ON \
    -DAPP_wbc_g1=ON \
    -DCCCL_DIR=${RECIPE_SYSROOT}/usr/local/cuda-${CUDA_VERSION}/lib/cmake/cccl \
    -DCMAKE_PROJECT_INCLUDE=${UNPACKDIR}/oe-providers.cmake \
    -DFLATC_EXECUTABLE=${STAGING_BINDIR_NATIVE}/flatc \
    -DHoloscan_DIR=${RECIPE_SYSROOT}${libdir}/cmake/holoscan \
    -Diceoryx2-cxx_DIR=${RECIPE_SYSROOT}${libdir}/cmake/iceoryx2-cxx \
    -Dnvtx3_DIR=${UNPACKDIR} \
    -Dzstd_DIR=${UNPACKDIR} \
    -DNVTX3_INCLUDE_DIR=${RECIPE_SYSROOT}/usr/local/cuda-${CUDA_VERSION}/include \
"

REQUIRED_DISTRO_FEATURES = "systemd"

ISAAC_PTEST_CMAKE = " \
    -DCMAKE_SKIP_RPATH=ON \
    -DISAAC_TEST_OUTPUT_DIR=. \
"
EXTRA_OECMAKE:append = "${@bb.utils.contains('DISTRO_FEATURES', 'ptest', ' ${ISAAC_PTEST_CMAKE}', '', d)}"

do_install:append() {
    install -d ${D}${sysconfdir}/systemd/network ${D}${sysconfdir}/sysctl.d
    printf '%s\n' \
        '[Match]' 'Name=mgbe0_0' '' \
        '[Link]' 'MTUBytes=9000' 'RequiredForOnline=no' '' \
        '[Network]' 'ConfigureWithoutCarrier=yes' 'Address=192.168.0.101/24' \
        'DHCP=no' 'LinkLocalAddressing=no' 'IPv6AcceptRA=no' 'LLDP=no' \
        'EmitLLDP=no' 'MulticastDNS=no' \
        > ${D}${sysconfdir}/systemd/network/10-hololink-mgbe0_0.network
    echo "net.core.rmem_max = 31326208" > ${D}${sysconfdir}/sysctl.d/52-hololink-rmem_max.conf

    install -d ${D}${ISAAC_INSTALL_PATH}/bin ${D}${ISAAC_INSTALL_PATH}/lib
    for i in \
        ${B}/applications/cuvslam_vb1940/cuvslam_vb1940 \
        ${B}/applications/gr00t_n1_7_wbc_g1/mock/mock_gr00t_n1_7_wbc_g1 \
        ${B}/applications/gr00t_n1_7_wbc_g1/real/real_gr00t_n1_7_wbc_g1 \
        ${B}/applications/gr00t_n1_7_wbc_g1/sim/sim_ucx_gr00t_n1_7_wbc_g1 \
        ${B}/applications/mcap_logger_reference/mcap_logger_reference \
        ${B}/applications/mock_build/mock_build \
        ${B}/applications/robot_control_benchmark/robot_control_benchmark \
        ${B}/applications/sipl_camera/sipl_camera \
        ${B}/applications/so101_reach/mock/mock_so101_reach \
        ${B}/applications/so101_reach/real/so101_reach_real \
        ${B}/applications/so101_sinus_motion/mock/mock_so101_sinus_motion \
        ${B}/applications/so101_sinus_motion/real/so101_sinus_motion_real \
        ${B}/applications/so101_sinus_motion/real/so101_motion_profile \
        ${B}/applications/so101_sinus_motion/sim/so101_sinus_motion_sim \
        ${B}/applications/wbc_g1/mock/mock_wbc_g1 \
        ${B}/applications/wbc_g1/real/unitree_g1_wbc \
        ${B}/applications/wbc_g1/sim/sim_ucx_wbc_g1 \
    ; do
        install -m 0755 $i ${D}${ISAAC_INSTALL_PATH}/bin/
    done

    for i in $(find ${B}/applications ${B}/common ${B}/modules ${B}/operators \( -type f -o -type l \) -name "*.so*"); do
        cp -P $i ${D}${ISAAC_INSTALL_PATH}/lib/
    done
    install -m 0644 $(find ${S}/.cache/resources/cuvslam -path "*/bin/libcuvslam.so" -print -quit) \
        ${D}${ISAAC_INSTALL_PATH}/lib/
    install -m 0644 ${ISAAC_DEPS_PATH}/foxglove-sdk/foxglove/lib/libfoxglove.so \
        ${D}${ISAAC_INSTALL_PATH}/lib/
    unitree_ddsc=$(find ${ISAAC_DEPS_PATH}/unitree_sdk2 -path "*/aarch64/libddsc.so" -print -quit)
    if [ -z "$unitree_ddsc" ]; then
        bbfatal "Unitree aarch64 DDS libraries not found"
    fi
    install -m 0644 $unitree_ddsc $(dirname $unitree_ddsc)/libddscxx.so ${D}${ISAAC_INSTALL_PATH}/lib/
    ln -s libddsc.so ${D}${ISAAC_INSTALL_PATH}/lib/libddsc.so.0
    ln -s libddscxx.so ${D}${ISAAC_INSTALL_PATH}/lib/libddscxx.so.0

    for i in ${D}${ISAAC_INSTALL_PATH}/bin/* ${D}${ISAAC_INSTALL_PATH}/lib/*.so; do
        patchelf --remove-rpath $i
    done

    # Create symlinks to the SDK libraries in the system lib directory.
    install -d ${D}${libdir}
    for i in $(find ${D}/${ISAAC_INSTALL_PATH}/lib -name "*.so*" -printf "%P\n"); do
        ln -s ${ISAAC_INSTALL_PATH}/lib/$i ${D}${libdir}
    done

    find ${S}/applications ${S}/common ${S}/operators -type f \
        \( -name "*.yaml" -o -name "*.json" -o -name "*.usda" \) \
        ! -path "*/ros2_bridge/*" ! -path "*/ros2_bridge_reference/*" | while read i; do
        dest=${D}${ISAAC_INSTALL_PATH}/${i#${S}/}
        install -d $(dirname $dest)
        install -m 0644 $i $dest
    done

    # Resource paths are symlinks into .cache; dereference them for deployment.
    install -d ${D}${ISAAC_INSTALL_PATH}/data
    cp -LR ${S}/data/. ${D}${ISAAC_INSTALL_PATH}/data/

    # Fail packaging rather than deploy an image with missing model resources.
    for i in \
        data/gr00t_n1_7/g1_apple_to_plate/action_head.onnx \
        data/gr00t_n1_7/g1_apple_to_plate/action_head.onnx.data \
        data/gr00t_n1_7/g1_apple_to_plate/backbone.onnx \
        data/gr00t_n1_7/g1_apple_to_plate/backbone.onnx.data \
        data/gr00t_n1_7/g1_apple_to_plate/decode_action.onnx \
        data/gr00t_n1_7/g1_apple_to_plate/preprocess_state.onnx \
        data/gr00t_n1_7/g1_apple_to_plate/preprocess_video.onnx \
        data/nvidia_wbc_agile_velocity_unitree_g1/unitree_g1_velocity_e2e.onnx \
        data/grip_reach_delta_policy_onnx/policy_fingertip_delta.onnx \
    ; do
        [ -s ${D}${ISAAC_INSTALL_PATH}/$i ] || bbfatal "Missing Isaac OS model: $i"
    done
}

FILES:${PN} += " \
    ${ISAAC_INSTALL_PATH} \
    ${libdir} \
"

do_install_ptest() {
    install -d ${D}${PTEST_PATH}/build ${D}${PTEST_PATH}/source ${D}${PTEST_PATH}/lib
    # MCAP follows BUILD_SHARED_LIBS and may instead be linked statically.
    if [ -f ${B}/_deps/mcap_builder-build/src/libmcap.so ]; then
        install -m 0644 ${B}/_deps/mcap_builder-build/src/libmcap.so ${D}${PTEST_PATH}/lib/
    fi
    install -m 0755 ${UNPACKDIR}/ctest-replay.py ${D}${PTEST_PATH}/
    sed -i 's|@ISAAC_LIBDIR@|${ISAAC_INSTALL_PATH}/lib|g' ${D}${PTEST_PATH}/run-ptest
    sed -i 's|@CPM_CMAKE_FILE@|${datadir}/cpm/CPM_0.42.0.cmake|g' ${D}${PTEST_PATH}/run-ptest

    # Keep the build-tree layout for CTest commands and test-only helper programs.
    (cd ${B} && find . -path '*/CMakeFiles' -prune -o -type f -perm -u+x ! -name '*.so*' -print) |
    while read -r program; do
        ${READELF} -h ${B}/$program >/dev/null 2>&1 || continue
        install -D -m 0755 ${B}/$program ${D}${PTEST_PATH}/build/$program
        patchelf --remove-rpath ${D}${PTEST_PATH}/build/$program
    done

    (cd ${B} && find applications common modules operators -type f -name '*.yaml') |
    while read -r file; do
        install -D -m 0644 ${B}/$file ${D}${PTEST_PATH}/build/$file
    done

    # Python/CMake tests locate their support files relative to the source tree.
    (cd ${S} && find applications common modules operators cmake tools -type f \
        \( -name '*.py' -o -name '*.cmake' -o -name '*.sh' -o -name '*.yaml' \
           -o -name '*.json' -o -name '*.fbs' -o -name '*.onnx' -o -name '*.txt' \)) |
    while read -r file; do
        install -D -m 0644 ${S}/$file ${D}${PTEST_PATH}/source/$file
    done
    install -m 0755 ${S}/isaac_os ${D}${PTEST_PATH}/source/
    install -m 0644 ${S}/pyproject.toml ${D}${PTEST_PATH}/source/
    ln -s ${ISAAC_INSTALL_PATH}/data ${D}${PTEST_PATH}/source/data

    # This ctest deliberately substitutes a tiny model for the deployed policy.
    install -D -m 0644 ${S}/operators/agile_wbc/tests/testdata/agile_wbc_stub.onnx \
        ${D}${PTEST_PATH}/build/applications/wbc_g1/mock/test_workdir/data/nvidia_wbc_agile_velocity_unitree_g1/unitree_g1_velocity_e2e.onnx

    ctest --test-dir ${B} --show-only=json-v1 >${WORKDIR}/isaac-tests.json
    ${PYTHON} ${UNPACKDIR}/gen-ctest-manifest.py \
        --tests ${WORKDIR}/isaac-tests.json \
        --build-dir ${B} --source-dir ${S} \
        --dart-config ${B}/DartConfiguration.tcl \
        --map ${B}=${PTEST_PATH}/build --map ${S}=${PTEST_PATH}/source \
        --alias ${S}=${B}/runtime --map ${B}/runtime=${PTEST_PATH}/source \
        --run-in ${B}/runtime \
        --run-in ${B}/applications/wbc_g1/mock/test_workdir \
        --host-tools-dir ${HOSTTOOLS_DIR} \
        --tool ${PYTHON}=${bindir}/python3 \
        --tool ${STAGING_BINDIR_NATIVE}/cmake=${bindir}/cmake \
        --unreplayable 'test_external_consumer=requires the build-host cross compiler and sysroot' \
        --unreplayable 'test_isaac_compile_link_options=requires the build-host cross compiler and sysroot' \
        --unreplayable 'resource_requirements=validates build-time resource fetching replaced by BitBake offline resources' \
        --unreplayable 'resource_download=validates build-time resource fetching replaced by BitBake offline resources' \
        --work-dir ${WORKDIR} --image ${D} \
        --output ${D}${PTEST_PATH}/tests.manifest.json
}

# The Rust C binding has no SONAME, so shlib scanning misses the benchmark dependency.
RDEPENDS:${PN} += "iceoryx2-c"
RDEPENDS:${PN}-ptest += "bash cmake coreutils cpm-cmake iceoryx2-c python3-modules"

FILES:${PN}-dev = " \
    ${ISAAC_INSTALL_PATH}/include \
    ${ISAAC_INSTALL_PATH}/lib/cmake \
"

FILES:${PN}-staticdev += " \
    ${ISAAC_INSTALL_PATH}/lib/*.a \
"

SYSROOT_DIRS = " \
    ${ISAAC_INSTALL_PATH} \
"

INSANE_SKIP:${PN} += "already-stripped buildpaths dev-so"
INSANE_SKIP:${PN}-dbg += "buildpaths"
