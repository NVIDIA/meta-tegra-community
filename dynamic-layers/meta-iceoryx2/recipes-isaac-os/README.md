## Isaac OS

`isaac-os` provides the Isaac OS `v0.12.0` release from
<https://github.com/nvidia-isaac/isaac-os> and its pinned application
resources. It uses the packaged Holoscan SDK, Holoscan Camera,
and iceoryx2 libraries. These recipes are available only when
meta-iceoryx2 is in the build.

Build the applications with:
```
bitbake isaac-os
```

When `ptest` is in `DISTRO_FEATURES`, add `isaac-os-ptest` to the image and
run its tests on the target with:
```
ptest-runner -t 7200 isaac-os
```

The target test package skips build-host integration tests;
it does not require Git in the image. The Git-backed provenance fixture is
disabled individually; the remaining tests still run.

## Host optimization for AGX Thor T5000

The `isaac-os-host-tuning` package applies the Isaac OS benchmark
host settings at every boot. It supports `jetson-agx-thor-devkit` (T5000),
with CPUs 0-7 reserved for housekeeping and CPUs 8-13 isolated for the
application. `demo-image-isaac-os` includes it by default on that machine.
Other images do not install it automatically.

The tuning package lives under `recipes-isaac-os`, and tegra-demo-distro's
Isaac OS image selects it and boots headlessly by default. The developer
configures kernel boot arguments and the default power mode in
`local.conf`; shared BSP recipes need no modification.

### Developer: configure before building

Use a dedicated build directory for this benchmark profile. Kernel boot
arguments and power-mode defaults affect other images built in that
directory too. Headless startup is defined only by `demo-image-isaac-os`.

After sourcing tegra-demo-distro's `setup-env`, add the following settings
to `$BUILDDIR/conf/local.conf`. Merge existing assignments first, especially
existing CPU-isolation arguments; do not append this block repeatedly.
Keep the `meta-iceoryx2` layer enabled.

```sh
cat << 'EOF' >> "$BUILDDIR/conf/local.conf"

# Isaac OS benchmark host: AGX Thor T5000, 14 logical CPUs.
MACHINE = "jetson-agx-thor-devkit"
TEGRA_DEFAULT_KERNEL = "linux-noble-nvidia-tegra-rt"

# Boot-time isolation: housekeeping 0-7, application CPUs 8-13.
UBOOT_EXTLINUX_KERNEL_ARGS:append = " isolcpus=domain,managed_irq,8-13 irqaffinity=0-7 kthread_cpus=0-7"

# T5000 qualified 120 W profile; a previously saved mode can override it.
NVPMODEL_CONFIG_DEFAULT = "1"

# Include the shipped preflight checker and target tests.
DISTRO_FEATURES:append = " ptest"

EOF

bitbake demo-image-isaac-os
```

On build hosts with limited RAM, cap PyTorch's CUDA compiler parallelism
separately in `local.conf`:

```bitbake
PARALLEL_MAKE:pn-pytorch = "-j 12"
```

`BB_NUMBER_THREADS` limits concurrent BitBake tasks, not compiler jobs
within each recipe. Adjust the compiler limit to the build host's memory.

Flash the newly built image using the normal tegra-demo-distro procedure.
No manual service enablement is needed on the flashed image. Changing
`local.conf` alone does not change an already flashed device.

### Desktop requirements for ptest

The image boots to `multi-user.target` by default, with desktop packages
still installed. To start the desktop on a running device:

```sh
systemctl start xserver-nodm.service
```

To make desktop startup persistent on that device, also run
`systemctl set-default graphical.target`. A developer can instead build
an image that boots graphically by adding this override to `local.conf`:

```bitbake
SYSTEMD_DEFAULT_TARGET:pn-demo-image-isaac-os = "graphical.target"
```

`ptest-runner` and non-graphical Isaac OS tests do not require a desktop.
The Holoscan test runner supports a headless DRM path, but windowed tests
may skip without X11 or Wayland; a headless run does not prove full graphics
test coverage. A full desktop environment is not required just to provide
a display server.

For graphical test coverage, start the image's existing X server, run the
relevant tests, then stop it before collecting benchmark results:

```sh
systemctl start xserver-nodm.service
ptest-runner -t 7200 holoscan-sdk
systemctl stop xserver-nodm.service
```

The Holoscan runner detects a local X11 or Wayland session. Review its
PASS/FAIL/SKIP results; GPU/display availability still affects individual tests.

### What the image applies

| Setting | Applied by |
| --- | --- |
| PREEMPT_RT kernel and CPU-isolation arguments | Developer's build configuration and generated boot entry |
| Default power mode 1 (120 W on T5000) | Generated `nvpmodel.conf`, applied by `nvpmodel.service` |
| Headless startup | Image default target `multi-user.target` |
| `kernel.sched_rt_runtime_us=-1` and `kernel.timer_migration=0` | `/etc/sysctl.d/90-isaac-os-host-tuning.conf` |
| CPU performance governors, maximum permitted CPU/GPU/EMC clocks, and disabled CPU idle states | `isaac-os-host-tuning.service`, using `jetson_clocks` after `nvpmodel.service` |
| GPU GPC/NVD runtime power control set to `on` | Tuning service, when the driver exposes those controls |
| Default IRQ affinity and unbound workqueue mask `ff` (CPUs 0-7) | Tuning service |

This is a benchmark profile: fixed clocks and disabled idle states increase
idle power, and disabling RT bandwidth throttling allows a runaway RT
thread to starve other work. Keep housekeeping CPUs available. The service
stops on shell errors and nonzero command exits; optional GPU controls may
be absent on some driver versions. The vendor `jetson_clocks` script can
return success after reporting an internal error, so a successful service
status alone is not sufficient: inspect its journal and run preflight.

### User: verify after flashing and before benchmarking

Run on the Jetson as root:

```sh
uname -a
cat /proc/cmdline
cat /sys/devices/system/cpu/isolated
systemctl is-enabled isaac-os-host-tuning.service
systemctl status isaac-os-host-tuning.service --no-pager
nvpmodel -q
jetson_clocks --show
sysctl kernel.sched_rt_runtime_us kernel.timer_migration
cat /proc/irq/default_smp_affinity
cat /sys/devices/virtual/workqueue/cpumask
systemctl get-default
systemctl is-active display-manager.service
python3 /usr/lib/isaac-os/ptest/source/tools/host_preflight.py --verbose
```

Expect isolated CPUs `8-13`, an enabled and successful tuning service,
120 W mode 1, fixed clocks, RT runtime `-1`, timer migration `0`, and CPU
masks equivalent to hexadecimal `ff` (leading zeros are normal).
The default target should be `multi-user.target`; `inactive` is the
expected display-manager result. Check that the running kernel is
PREEMPT_RT and that preflight has no unexplained warnings or errors.
For service failures, inspect `journalctl -u isaac-os-host-tuning.service -b`.

### Settings that still need post-flash attention

A saved mode in `/var/lib/nvpmodel` can override the image's default mode.
If `nvpmodel -q` does not report 120 W mode 1, run:

```sh
nvpmodel -m 1
```

Follow any reboot request before locking clocks. After reboot the service
reapplies tuning automatically; if no reboot was required, run
`systemctl restart isaac-os-host-tuning.service`. Repeat preflight.

Image settings cannot guarantee every IRQ or kernel thread stays off the
isolated CPUs, or prevent thermal/power throttling. Verify routing and
actual clocks under load. Manually launched desktops are also outside
the default-target setting. Preflight is a snapshot, not continuous
monitoring.

Application thread affinity, RT priorities, Green Context SM allocation,
the readiness run, and profiling/report windows remain part of the
benchmark launch procedure. Optional tickless/RCU offload settings are
not enabled by this profile; they need corresponding kernel support and
were not used by the reference benchmark.

To omit the tuning package from future Isaac OS images, add this override
to `local.conf`:

```bitbake
CORE_IMAGE_BASE_INSTALL:remove:pn-demo-image-isaac-os = "isaac-os-host-tuning"
```

Also remove the associated kernel boot and power-mode overrides when
returning to the untuned configuration, then rebuild and flash. Headless
startup is independent of tuning-package selection; use the graphical
target override above if desktop startup is wanted.
Disabling the tuning service alone does not undo the separate sysctl or
boot configuration.
