# SPDX-License-Identifier: MIT
from pathlib import Path
import subprocess
import tempfile
import unittest


class DependencyPatchesTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        recipe, = Path(__file__).resolve().parents[1].glob("isaac-os_*.bb")
        body = recipe.read_text().split("isaac_patch_dependencies() {", 1)[1].split("\n}", 1)[0]
        self.command = body.replace("${S}", str(self.root)).replace(
            "${ISAAC_DEPS_PATH}", str(self.root / "deps")
        )
        self.files = []
        for name, patches in (
            ("ftservo_sdk", ["ftservo/bounded-serial-read.patch"]),
            ("unitree_sdk2", ["unitree-sdk2/cxx20-template-id-destructor.patch"]),
            ("mcap_builder", ["mcap_builder/use_libzstd_static_target.patch",
                              "mcap_builder/switch_mcap_dependency_download_to_git_clone.patch"]),
        ):
            repo = self.root / "deps" / name
            repo.mkdir(parents=True)
            subprocess.run(["git", "init", "-q", str(repo)], check=True)
            for index, patch in enumerate(patches):
                source = repo / f"file{index}"
                source.write_text("before\n")
                self.files.append(source)
                path = self.root / "third_party" / patch
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(
                    f"--- a/{source.name}\n+++ b/{source.name}\n"
                    "@@ -1 +1 @@\n-before\n+after\n"
                )

    def run_patches(self):
        return subprocess.run(["sh", "-ec", self.command], capture_output=True, text=True)

    def test_repeated_patch_step_preserves_applied_changes(self):
        for attempt in range(2):
            with self.subTest(attempt=attempt):
                result = self.run_patches()
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertTrue(all(path.read_text() == "after\n" for path in self.files))

    def test_incompatible_dependency_still_fails(self):
        self.files[0].write_text("diverged\n")
        result = self.run_patches()
        self.assertNotEqual(result.returncode, 0)
        self.assertEqual(self.files[0].read_text(), "diverged\n")


if __name__ == "__main__":
    unittest.main()
