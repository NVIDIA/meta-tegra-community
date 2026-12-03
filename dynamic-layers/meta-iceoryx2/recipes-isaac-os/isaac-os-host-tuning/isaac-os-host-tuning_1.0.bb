SUMMARY = "AGX Thor T5000 host tuning for Isaac OS benchmarks"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = " \
    file://isaac-os-host-tuning \
    file://isaac-os-host-tuning.service \
    file://90-isaac-os-host-tuning.conf \
"
S = "${UNPACKDIR}"

COMPATIBLE_MACHINE = "^jetson-agx-thor-devkit$"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit features_check systemd

REQUIRED_DISTRO_FEATURES = "systemd"
RDEPENDS:${PN} = "tegra-nvpmodel tegra-tools-jetson-clocks"
SYSTEMD_SERVICE:${PN} = "isaac-os-host-tuning.service"
SYSTEMD_AUTO_ENABLE:${PN} = "enable"

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    install -d ${D}${libexecdir} ${D}${systemd_system_unitdir} ${D}${sysconfdir}/sysctl.d
    install -m 0755 ${S}/isaac-os-host-tuning ${D}${libexecdir}/
    install -m 0644 ${S}/isaac-os-host-tuning.service ${D}${systemd_system_unitdir}/
    sed -i 's|@LIBEXECDIR@|${libexecdir}|g' ${D}${systemd_system_unitdir}/isaac-os-host-tuning.service
    install -m 0644 ${S}/90-isaac-os-host-tuning.conf ${D}${sysconfdir}/sysctl.d/
}
