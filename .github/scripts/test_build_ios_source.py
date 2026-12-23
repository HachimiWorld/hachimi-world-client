import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_ios_source import build_alt_source, clean_markdown_changelog

REPO_ROOT = Path(__file__).resolve().parents[2]


def load_template(channel: str) -> dict:
    return json.loads((REPO_ROOT / ".github" / "ios" / f"source-template.{channel}.json").read_text(encoding="utf-8"))


def make_row(
    version_name: str,
    version_number: int,
    release_time: str,
    *,
    bundle_id: str = "world.hachimi.app",
    short_version: str | None = None,
    min_os: str = "16.0",
    changelog: str = "## Features\n1. Item",
    size: int = 23_189_069,
    url: str | None = None,
    sha256: str | None = "abc123",
    metadata_override: dict | None = None,
) -> dict:
    meta = (
        metadata_override
        if metadata_override is not None
        else {
            "bundle_id": bundle_id,
            "short_version": short_version or version_name.lstrip("v"),
            "min_os_version": min_os,
            "entitlements": [],
            "privacy": {"NSPhotoLibraryAddUsageDescription": "保存图片"},
        }
    )
    return {
        "version_name": version_name,
        "version_number": version_number,
        "changelog": changelog,
        "variant": "release-ios",
        "url": url or f"https://storage.hachimi.world/distribution/ios/hachimi-{version_number}.ipa",
        "size": size,
        "sha256": sha256,
        "public_metadata": meta,
        "release_time": release_time,
    }


class BuildIosSourceTests(unittest.TestCase):
    def test_clean_markdown_changelog(self) -> None:
        raw = "## Features 新功能\r\n\r\n\r\n1. A\r\n### Fixes 修复\r\n1. B\r\n\r\n"
        self.assertEqual(clean_markdown_changelog(raw), "Features 新功能\n\n1. A\nFixes 修复\n1. B")

    def test_filters_mismatched_bundle_dedupes_and_mirrors_latest(self) -> None:
        tpl = load_template("release")
        rows = [
            make_row("1.10.1", 266, "2026-12-22T10:00:00Z", bundle_id="world.hachimi.app.beta"),
            make_row("v1.10.1", 266, "2026-12-22T09:00:00.123456Z", sha256="BEC194"),
            make_row("1.10.1", 266, "2026-12-22T08:00:00Z", min_os="18.2"),
            make_row("1.10.0", 265, "2026-12-21T10:00:00Z", metadata_override={}),
        ]
        src = build_alt_source(
            tpl,
            rows,
            expected_bundle_id="world.hachimi.app",
            expected_short_version="1.10.1",
            expected_build_version="266",
            expected_download_url="https://storage.hachimi.world/distribution/ios/hachimi-266.ipa",
        )
        self.assertEqual(src["sourceURL"], "https://storage.hachimi.world/distribution/ios/altstore/source.json")
        app = src["apps"][0]
        self.assertEqual(len(app["versions"]), 1)
        self.assertEqual(app["version"], "1.10.1")
        self.assertEqual(app["versionDate"], "2026-12-22T09:00:00Z")
        self.assertEqual(app["downloadURL"], app["versions"][0]["downloadURL"])
        self.assertEqual(app["minOSVersion"], "16.0")
        self.assertEqual(app["versions"][0]["sha256"], "bec194")
        self.assertEqual(app["versionDescription"], "Features\n1. Item")
        self.assertEqual(app["appPermissions"]["privacy"], {"NSPhotoLibraryAddUsageDescription": "保存图片"})

    def test_caps_at_ten_and_supports_beta_git_describe(self) -> None:
        tpl = load_template("beta")
        rows = [
            make_row(
                f"1.10.0-{i}-gabcdef",
                260 + i,
                f"2026-12-22T09:{i:02d}:00Z",
                bundle_id="world.hachimi.app.beta",
                short_version=f"1.10.{i}",
            )
            for i in range(12, 0, -1)
        ]
        src = build_alt_source(tpl, rows, max_versions=10)
        app = src["apps"][0]
        self.assertEqual(src["sourceURL"], "https://storage.hachimi.world/distribution/beta/ios/altstore/beta-source.json")
        self.assertEqual(len(app["versions"]), 10)
        self.assertEqual(app["version"], "1.10.12")
        self.assertEqual(app["versions"][-1]["version"], "1.10.3")

    def test_rejects_latest_mismatch(self) -> None:
        tpl = load_template("release")
        rows = [make_row("1.10.0", 265, "2026-12-21T10:00:00Z")]
        with self.assertRaisesRegex(ValueError, "Latest version mismatch"):
            build_alt_source(tpl, rows, expected_short_version="1.10.1")

    def test_main_accepts_paginated_version_page_response(self) -> None:
        import tempfile
        from build_ios_source import main

        with tempfile.TemporaryDirectory() as tmp:
            page_path = Path(tmp) / "page.json"
            out_path = Path(tmp) / "source.json"
            page_path.write_text(
                json.dumps({
                    "ok": True,
                    "data": {
                        "data": [
                            make_row("1.10.1", 266, "2026-12-22T10:00:00Z"),
                            make_row("1.9.4", 250, "2026-12-10T10:00:00Z", metadata_override=None) | {"public_metadata": None},
                        ],
                        "page_index": 0,
                        "page_size": 50,
                        "total": 2,
                    },
                }),
                encoding="utf-8",
            )
            rc = main([
                "--template", str(REPO_ROOT / ".github" / "ios" / "source-template.release.json"),
                "--versions-json", str(page_path),
                "--output", str(out_path),
                "--expected-bundle-id", "world.hachimi.app",
                "--expected-short-version", "1.10.1",
                "--expected-build-version", "266",
            ])
            self.assertEqual(rc, 0)
            written = json.loads(out_path.read_text(encoding="utf-8"))
            self.assertEqual(len(written["apps"][0]["versions"]), 1)
            self.assertEqual(written["apps"][0]["version"], "1.10.1")


if __name__ == "__main__":
    unittest.main()
