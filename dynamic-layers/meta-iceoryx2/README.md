# Holoscan 5.1 Yocto integration with meta-iceoryx2

Register NVIDIA’s `meta-iceoryx2` provider layer to enable the dynamic layer’s
Holoscan SDK, Camera and Sensor Bridge recipes. The provider recipes select
the iceoryx2 sources for this release.

## Prepare tegra-demo-distro

Use the [tegra-demo-distro](https://github.com/NVIDIA/tegra-demo-distro)
revision for Holoscan 5.1 and initialize its pinned submodules. The
`repos/meta-tegra-community` gitlink selects the corresponding community-layer
revision; keep that exact layer selection when preparing the build.

From the distro checkout's root, initialize its submodules and add the provider
release tag that matches this integration:

```sh
git submodule update --init --recursive && (
    cd repos &&
    git clone --branch holoscan-sdk-5.1.0 --single-branch \
        https://github.com/nvidia-holoscan/meta-iceoryx2 &&
    cd ../layers &&
    ln -s ../repos/meta-iceoryx2
)
```

## Configure and build for Jetson AGX Thor

The selected configuration uses `jetson-agx-thor-devkit` and
`tegrademo-extended`. From the distro checkout's root:

```sh
. ./setup-env --machine jetson-agx-thor-devkit \
    --distro tegrademo-extended build-holoscan-5.1
bitbake-layers add-layer ../layers/meta-iceoryx2
```

The setup script changes the shell's working directory to the build directory.
Enable PTest explicitly in that build's `conf/local.conf`;
`tegrademo-extended` does not enable it automatically:

```bitbake
DISTRO_FEATURES:append = " ptest"
```

```sh
bitbake holoscan-sdk holoscan-camera
bitbake demo-image-holoscan
```

The image already selects the SDK and Camera packagegroups and their PTest
packages when `ptest` is enabled; no additional `IMAGE_INSTALL` entries are
needed for them. After flashing and completing the platform/camera setup,
run the installed suites on the target:

```sh
ptest-runner holoscan-sdk
ptest-runner holoscan-camera
```
