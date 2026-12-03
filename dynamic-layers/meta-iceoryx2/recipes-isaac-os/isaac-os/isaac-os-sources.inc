# BitBake owns every source/resource download; CMake consumes local inputs only.
ISAAC_DEPS_PATH = "${S}/third_party/oe"

SRC_URI += " \
    git://github.com/ftservo/FTServo_Linux.git;protocol=https;nobranch=1;name=ftservo;destsuffix=${BP}/third_party/oe/ftservo_sdk \
    git://github.com/unitreerobotics/unitree_sdk2.git;protocol=https;nobranch=1;name=unitree;destsuffix=${BP}/third_party/oe/unitree_sdk2 \
    git://github.com/olympus-robotics/mcap_builder.git;protocol=https;nobranch=1;name=mcapbuilder;destsuffix=${BP}/third_party/oe/mcap_builder \
    git://github.com/foxglove/mcap.git;protocol=https;nobranch=1;name=mcap;destsuffix=${BP}/third_party/oe/mcap \
    https://github.com/foxglove/foxglove-sdk/releases/download/sdk%2Fv0.14.3/foxglove-v0.14.3-cpp-aarch64-unknown-linux-gnu.zip;name=foxglove;subdir=${BP}/third_party/oe/foxglove-sdk \
    https://repo.download.nvidia.com/jetson/common/pool/main/n/nvidia-video-codec-sdk/nvidia-video-codec-sdk_13.0.37-2_arm64.deb;name=nvcodec;subdir=${BP}/third_party/oe/nv_video_codec_sdk \
"
SRCREV_ftservo = "064a6dbf814477b970959b5b01b2fc9bc594afa3"
SRCREV_unitree = "811bc77cdcffb4691d4b40172f9a57857bf6cffb"
SRCREV_mcapbuilder = "d6f3662b7204341797eaeca5ff97b8f659d02bda"
SRCREV_mcap = "9e7838c3ea51336d84141a80e2ffb15c589d2f54"
SRCREV_FORMAT:append = "_ftservo_unitree_mcapbuilder_mcap"
SRC_URI[foxglove.sha256sum] = "58a8f3ae5898d03344869cb68327e85adf90c909ac9e9b60587773d11d7ebff9"
SRC_URI[nvcodec.sha256sum] = "63047d99b1b65d472b48dac2c821d26a32c102a42c2e20c8df499b1194216c36"

# Preserve upstream resource identities, including both GR00T model bundles.
# Hash-qualified filenames prevent collisions between the bundles.
SRC_URI += " \
    https://github.com/nvidia-isaac/cuVSLAM/releases/download/v17.0.1/cuvslam-cpp-17.0.1-thor-cuda13.0.1-ubuntu24.04.tar.gz;name=cuvslam;downloadfilename=e5ee5e47e8812b04755232d60949dd62bd86619b53dac038ba5941e91878913e-cuvslam-cpp-17.0.1-thor-cuda13.0.1-ubuntu24.04.tar.gz;unpack=0;subdir=isaac-resources \
    https://github.com/nvidia-isaac/WBC-AGILE/raw/v1.2/agile/data/policy/velocity_g1/unitree_g1_velocity_e2e.onnx;name=nvidia_wbc_agile_velocity_unitree_g1;downloadfilename=8995f2462ba2d0d83afe08905148f6373990d50018610663a539225d268ef33b-unitree_g1_velocity_e2e.onnx;unpack=0;subdir=isaac-resources \
    https://artifactory.pdx.nvidia.com/artifactory/sw-holoscan-generic-local/data/isaac_os/models/grip/reach/policy_fingertip_delta.onnx;name=grip_reach_delta_policy_onnx;downloadfilename=25e08afb6bc6cd62e669996303e8cd1f7a0a2aaa98e6b808b544a7d2b51e308f-policy_fingertip_delta.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/action_head.onnx.data;name=gr00t_n1_7_g1_apple_to_plate_action_head_data;downloadfilename=e089c3f6285bdd450d8713234320d80e532e5ed543ae05db392656e92c842457-action_head.onnx.data;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/action_head.onnx;name=gr00t_n1_7_g1_apple_to_plate_action_head_onnx;downloadfilename=5673ec0559786ac4bb3aadd328afd08bcd416cf758e0b3d42099546ce144e896-action_head.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/backbone.onnx.data;name=gr00t_n1_7_g1_apple_to_plate_backbone_data;downloadfilename=78dbdaf48fdfea13dd1f125e7e17cae982c605fec0d41be2a9c64c812fd63832-backbone.onnx.data;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/backbone.onnx;name=gr00t_n1_7_g1_apple_to_plate_backbone_onnx;downloadfilename=ea2d384302994a26e674f0ec4908879f5e7b808965d9119207a260d56e2833a1-backbone.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/decode_action.onnx;name=gr00t_n1_7_g1_apple_to_plate_decode_action;downloadfilename=9f96907df55558c09e11265b02bc97424f0b40ed57cac2d2f63b8c850b0e76c1-decode_action.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/preprocess_state.onnx;name=gr00t_n1_7_g1_apple_to_plate_preprocess_state;downloadfilename=81982f70fa8d62d36c3b47606c80dcc3c8cce08001e395348492ea7c402ffe6b-preprocess_state.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GR00T-N1.7-ApplePnP-V1/resolve/90caf594a5f1ce32e114103d6debf3ffabdb802d/preprocess_video.onnx;name=gr00t_n1_7_g1_apple_to_plate_preprocess_video;downloadfilename=0bd9e5752cc3715fda896271e86db83ba3f8f650522f851086157bc9b0f6f39a-preprocess_video.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/action_head.onnx.data;name=gr00t_n1_7_g1_static_apple_sim_action_head_data;downloadfilename=3d81ca3b672c2e7ee68170a4fc8749bfe3e10eb84bfcdbd5377b4b3fd0922ae1-action_head.onnx.data;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/action_head.onnx;name=gr00t_n1_7_g1_static_apple_sim_action_head_onnx;downloadfilename=50f4f8e38a8311cc581e34bd4e305590f12117c04cb5cbe0e438172359911ca8-action_head.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/backbone.onnx.data;name=gr00t_n1_7_g1_static_apple_sim_backbone_data;downloadfilename=afcefc517d3f477187f3a55f69c632c88309ba84f841fcf7e394b11733935432-backbone.onnx.data;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/backbone.onnx;name=gr00t_n1_7_g1_static_apple_sim_backbone_onnx;downloadfilename=ea2d384302994a26e674f0ec4908879f5e7b808965d9119207a260d56e2833a1-backbone.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/decode_action.onnx;name=gr00t_n1_7_g1_static_apple_sim_decode_action;downloadfilename=13cef938a2d07b98e79a7666c67f81ea4ea7b97091c75494b4f932c0df62cf5d-decode_action.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/preprocess_state.onnx;name=gr00t_n1_7_g1_static_apple_sim_preprocess_state;downloadfilename=33b5eff99674daac13d65a92b5274efc5efd52b0ad21618ebcbf2327394555fa-preprocess_state.onnx;unpack=0;subdir=isaac-resources \
    https://huggingface.co/nvidia/GN1x-Tuned-Arena-G1-Static-PickNPlace/resolve/7f78bebf1a90131e7304beacfcd47eb27bad16ab/exports/g1-static-apple-b1-480x640/onnx/leapp-0.5.2/preprocess_video.onnx;name=gr00t_n1_7_g1_static_apple_sim_preprocess_video;downloadfilename=0bd9e5752cc3715fda896271e86db83ba3f8f650522f851086157bc9b0f6f39a-preprocess_video.onnx;unpack=0;subdir=isaac-resources \
"
SRC_URI[cuvslam.sha256sum] = "e5ee5e47e8812b04755232d60949dd62bd86619b53dac038ba5941e91878913e"
SRC_URI[nvidia_wbc_agile_velocity_unitree_g1.sha256sum] = "8995f2462ba2d0d83afe08905148f6373990d50018610663a539225d268ef33b"
SRC_URI[grip_reach_delta_policy_onnx.sha256sum] = "25e08afb6bc6cd62e669996303e8cd1f7a0a2aaa98e6b808b544a7d2b51e308f"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_action_head_data.sha256sum] = "e089c3f6285bdd450d8713234320d80e532e5ed543ae05db392656e92c842457"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_action_head_onnx.sha256sum] = "5673ec0559786ac4bb3aadd328afd08bcd416cf758e0b3d42099546ce144e896"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_backbone_data.sha256sum] = "78dbdaf48fdfea13dd1f125e7e17cae982c605fec0d41be2a9c64c812fd63832"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_backbone_onnx.sha256sum] = "ea2d384302994a26e674f0ec4908879f5e7b808965d9119207a260d56e2833a1"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_decode_action.sha256sum] = "9f96907df55558c09e11265b02bc97424f0b40ed57cac2d2f63b8c850b0e76c1"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_preprocess_state.sha256sum] = "81982f70fa8d62d36c3b47606c80dcc3c8cce08001e395348492ea7c402ffe6b"
SRC_URI[gr00t_n1_7_g1_apple_to_plate_preprocess_video.sha256sum] = "0bd9e5752cc3715fda896271e86db83ba3f8f650522f851086157bc9b0f6f39a"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_action_head_data.sha256sum] = "3d81ca3b672c2e7ee68170a4fc8749bfe3e10eb84bfcdbd5377b4b3fd0922ae1"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_action_head_onnx.sha256sum] = "50f4f8e38a8311cc581e34bd4e305590f12117c04cb5cbe0e438172359911ca8"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_backbone_data.sha256sum] = "afcefc517d3f477187f3a55f69c632c88309ba84f841fcf7e394b11733935432"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_backbone_onnx.sha256sum] = "ea2d384302994a26e674f0ec4908879f5e7b808965d9119207a260d56e2833a1"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_decode_action.sha256sum] = "13cef938a2d07b98e79a7666c67f81ea4ea7b97091c75494b4f932c0df62cf5d"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_preprocess_state.sha256sum] = "33b5eff99674daac13d65a92b5274efc5efd52b0ad21618ebcbf2327394555fa"
SRC_URI[gr00t_n1_7_g1_static_apple_sim_preprocess_video.sha256sum] = "0bd9e5752cc3715fda896271e86db83ba3f8f650522f851086157bc9b0f6f39a"
