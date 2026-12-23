import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from extract_ios_metadata import build_metadata


class ExtractIosMetadataTests(unittest.TestCase):
    def _base_plist(self) -> dict:
        return {
            "CFBundleIdentifier": "world.hachimi.app",
            "CFBundleShortVersionString": "1.10.0",
            "CFBundleVersion": "265",
            "CFBundleDisplayName": "基米天堂",
            "MinimumOSVersion": "16.0",
            "NSPhotoLibraryAddUsageDescription": "用于将动态中的图片存入相册。",
            "UIBackgroundModes": ["audio", "fetch", "processing"],
        }

    def test_extracts_valid_metadata(self) -> None:
        meta = build_metadata(
            self._base_plist(),
            macho_minos="16.0",
            entitlements=[],
            expected_bundle_id="world.hachimi.app",
            expected_short_version="1.10.0",
            expected_build_version="265",
        )
        self.assertEqual(
            meta,
            {
                "bundle_id": "world.hachimi.app",
                "short_version": "1.10.0",
                "min_os_version": "16.0",
                "display_name": "基米天堂",
                "entitlements": [],
                "privacy": {
                    "NSPhotoLibraryAddUsageDescription": "用于将动态中的图片存入相册。"
                },
            },
        )

    def test_rejects_mismatched_bundle_or_version(self) -> None:
        with self.assertRaisesRegex(ValueError, "CFBundleIdentifier mismatch"):
            build_metadata(self._base_plist(), expected_bundle_id="world.hachimi.app.beta")
        with self.assertRaisesRegex(ValueError, "CFBundleShortVersionString mismatch"):
            build_metadata(self._base_plist(), expected_short_version="1.9.4")
        with self.assertRaisesRegex(ValueError, "CFBundleVersion mismatch"):
            build_metadata(self._base_plist(), expected_build_version="266")

    def test_rejects_macho_minos_mismatch(self) -> None:
        with self.assertRaisesRegex(ValueError, "does not match Mach-O minos"):
            build_metadata(self._base_plist(), macho_minos="18.2")


if __name__ == "__main__":
    unittest.main()
