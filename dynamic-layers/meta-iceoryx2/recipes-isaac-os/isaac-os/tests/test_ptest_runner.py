#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest


class IsaacPtestRunnerTest(unittest.TestCase):
    def test_manifest_relocates_option_paths_and_preserves_missing_outputs(self):
        generator = Path(__file__).resolve().parents[1] / "isaac-os/gen-ctest-manifest.py"
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            build, source, image = (root / name for name in ("build", "source", "image"))
            for directory in (build, source, image / "ptest"):
                directory.mkdir(parents=True)
            (source / "config.yaml").touch()
            (image / "ptest/config.yaml").touch()
            (build / "DartConfiguration.tcl").write_text("TimeOut: 1500\n")
            arguments = [f"{flag}={source}/config.yaml" for flag in
                         ("--config-path", "-DINPUT:FILEPATH", "CONFIG")]
            arguments.append(f"--output-path={build}/result")
            (root / "tests.json").write_text(json.dumps({"tests": [{
                "name": "fixture", "command": ["/usr/bin/true", *arguments], "properties": []
            }]}))
            subprocess.run([
                sys.executable, str(generator), "--tests", str(root / "tests.json"),
                "--build-dir", str(build), "--source-dir", str(source),
                "--dart-config", str(build / "DartConfiguration.tcl"),
                "--map", f"{source}=/ptest", "--work-dir", str(root),
                "--image", str(image), "--output", str(root / "manifest.json"),
            ], check=True, capture_output=True, text=True)
            manifest = json.loads((root / "manifest.json").read_text())
            self.assertEqual(manifest["not_replayable"], [])
            self.assertEqual(manifest["tests"][0]["command"], [
                "/usr/bin/true", "--config-path=/ptest/config.yaml",
                "-DINPUT:FILEPATH=/ptest/config.yaml", "CONFIG=/ptest/config.yaml",
                "--output-path=@SCRATCH@/result",
            ])

    def test_reports_results_and_propagates_failures_from_installed_tests(self):
        recipe = Path(__file__).resolve().parents[1]
        runner = recipe / "isaac-os/run-ptest"
        self.assertTrue(runner.is_file(), "Isaac has no installed ptest runner")
        with tempfile.TemporaryDirectory(prefix="isaac ptest ") as temporary:
            payload = Path(temporary)
            (payload / "run-ptest").write_text(
                runner.read_text().replace("@ISAAC_LIBDIR@", "/opt/nvidia/isaac-os/lib")
            )
            shutil.copyfile(
                recipe.parents[1] / "recipes-holoscan/holoscan-sdk/holoscan-sdk/ctest-replay.py",
                payload / "ctest-replay.py",
            )
            for status, verdict, exit_code in ((0, "PASS", 0), (77, "SKIP", 0), (1, "FAIL", 1)):
                with self.subTest(status=status):
                    test = dict(
                        name="fixture", command=[sys.executable, "-c", f"raise SystemExit({status})"],
                        working_directory="@SCRATCH@", scratch_dirs=[], timeout=5,
                        pass_regular_expression=[], fail_regular_expression=[],
                        skip_regular_expression=[], skip_return_code=77, will_fail=False,
                    )
                    (payload / "tests.manifest.json").write_text(json.dumps(dict(
                        default_timeout=5, tests=[test], discoveries=[], not_replayable=[]
                    )))
                    result = subprocess.run(
                        ["sh", str(payload / "run-ptest")], cwd="/", text=True,
                        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=10,
                    )
                    self.assertEqual(result.returncode, exit_code, result.stdout)
                    self.assertIn(f"{verdict}: isaac-os:fixture", result.stdout)


if __name__ == "__main__":
    unittest.main()
