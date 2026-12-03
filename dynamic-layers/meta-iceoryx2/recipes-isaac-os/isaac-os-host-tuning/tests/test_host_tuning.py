#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


class HostTuningTest(unittest.TestCase):
    def setUp(self):
        source = Path(__file__).resolve().parents[1] / "files/isaac-os-host-tuning"
        self.assertTrue(source.is_file(), "The host tuning script is missing")
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.policies = ["sys/devices/system/cpu/cpufreq/policy0/scaling_governor",
                         "sys/devices/system/cpu/cpufreq/policy2/scaling_governor"]
        self.controls = ["sys/class/devfreq/gpu-gpc-0/power/control",
                         "sys/class/devfreq/gpu-nvd-0/power/control"]
        self.masks = ["proc/irq/default_smp_affinity",
                      "sys/devices/virtual/workqueue/cpumask"]
        for name in self.policies + self.controls + self.masks:
            path = self.root / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text("original\n")
        self.script = self.root / "tune"
        self.script.write_text(source.read_text().replace("/sys/", f"{self.root}/sys/")
                               .replace("/proc/", f"{self.root}/proc/"))
        (self.root / "bin").mkdir()
        self.clocks = self.root / "bin/jetson_clocks"
        self.clocks.write_text(
            "#!/bin/sh\nset -e\n" + "".join(
                f'test "$(cat \'{self.root / name}\')" = performance\n'
                for name in self.policies
            ) + f"touch '{self.root}/clocks-called'\n"
        )
        self.clocks.chmod(0o755)

    def run_tuning(self):
        return subprocess.run(
            ["sh", str(self.script)], capture_output=True, text=True,
            env={**os.environ, "PATH": f"{self.root}/bin:{os.environ['PATH']}"},
            timeout=5,
        )

    def test_applies_tuning_with_governors_set_before_clock_lock(self):
        result = self.run_tuning()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue((self.root / "clocks-called").exists())
        for name in self.controls:
            self.assertEqual((self.root / name).read_text(), "on\n")
        for name in self.masks:
            self.assertEqual((self.root / name).read_text(), "ff\n")

    def test_absent_optional_gpu_controls_do_not_prevent_cpu_tuning(self):
        shutil.rmtree(self.root / "sys/class/devfreq")
        result = self.run_tuning()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue((self.root / "clocks-called").exists())
        for name in self.masks:
            self.assertEqual((self.root / name).read_text(), "ff\n")

    def test_clock_failure_stops_tuning_and_preserves_later_settings(self):
        self.clocks.write_text("#!/bin/sh\nexit 42\n")
        result = self.run_tuning()
        self.assertEqual(result.returncode, 42, result.stderr)
        for name in self.controls + self.masks:
            self.assertEqual((self.root / name).read_text(), "original\n")


if __name__ == "__main__":
    unittest.main()
