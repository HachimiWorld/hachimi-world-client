#!/usr/bin/env python3
"""Extract and validate iOS app bundle metadata for /version/publish and AltSource generation.

Reads real values from the built `HachimiWorld.app` bundle (`Info.plist`, Mach-O `LC_BUILD_VERSION`,
and `codesign` entitlements) so published metadata can never drift from the shipped IPA.
"""

from __future__ import annotations

import argparse
import json
import os
import plistlib
import re
import subprocess
import sys
from pathlib import Path
from typing import Any


MIN_OS_PATTERN = re.compile(r"^\d+(?:\.\d+){0,2}$")
MACHO_MINOS_PATTERN = re.compile(r"\bminos\s+(\d+(?:\.\d+){0,2})\b")


def extract_plist(app_path: Path) -> dict[str, Any]:
    plist_path = app_path / "Info.plist"
    if not plist_path.is_file():
        raise ValueError(f"Info.plist not found at {plist_path}")
    with plist_path.open("rb") as f:
        data = plistlib.load(f)
    if not isinstance(data, dict):
        raise ValueError("Info.plist root must be a dictionary")
    return data


def read_macho_minos(app_path: Path, executable_name: str) -> str:
    exec_path = app_path / executable_name
    if not exec_path.is_file():
        raise ValueError(f"Executable not found at {exec_path}")
    proc = subprocess.run(
        ["otool", "-l", str(exec_path)],
        check=True,
        capture_output=True,
        text=True,
    )
    match = MACHO_MINOS_PATTERN.search(proc.stdout)
    if not match:
        raise ValueError(f"Could not find LC_BUILD_VERSION minos in {exec_path}")
    return match.group(1)


def read_entitlements(app_path: Path) -> list[str]:
    # Unsigned archives have no embedded entitlements; treat that cleanly as empty.
    proc = subprocess.run(
        ["codesign", "-d", "--entitlements", ":-", str(app_path)],
        capture_output=True,
        text=False,
    )
    if proc.returncode != 0 or not proc.stdout.strip():
        return []
    xml_start = proc.stdout.find(b"<?xml")
    if xml_start < 0:
        return []
    try:
        parsed = plistlib.loads(proc.stdout[xml_start:])
    except Exception:
        return []
    if not isinstance(parsed, dict):
        return []
    # Filter to enabled/non-empty entitlements, sorted for deterministic output.
    keys = []
    for key, value in parsed.items():
        if value is False or value is None or value == "" or value == []:
            continue
        keys.append(str(key))
    return sorted(keys)


def normalize_os_version(version: str) -> tuple[int, ...]:
    parts = [int(p) for p in version.split(".")]
    while len(parts) < 3:
        parts.append(0)
    return tuple(parts)


def build_metadata(
    plist: dict[str, Any],
    *,
    macho_minos: str | None = None,
    entitlements: list[str] | None = None,
    expected_bundle_id: str | None = None,
    expected_short_version: str | None = None,
    expected_build_version: str | None = None,
) -> dict[str, Any]:
    bundle_id = str(plist.get("CFBundleIdentifier") or "").strip()
    short_version = str(plist.get("CFBundleShortVersionString") or "").strip()
    build_version = str(plist.get("CFBundleVersion") or "").strip()
    min_os_version = str(plist.get("MinimumOSVersion") or "").strip()
    display_name = str(plist.get("CFBundleDisplayName") or plist.get("CFBundleName") or "").strip()

    if not bundle_id:
        raise ValueError("Missing CFBundleIdentifier in Info.plist")
    if not short_version:
        raise ValueError("Missing CFBundleShortVersionString in Info.plist")
    if not build_version:
        raise ValueError("Missing CFBundleVersion in Info.plist")
    if not MIN_OS_PATTERN.match(min_os_version):
        raise ValueError(f"Invalid MinimumOSVersion: {min_os_version!r}")

    if expected_bundle_id and bundle_id != expected_bundle_id:
        raise ValueError(
            f"CFBundleIdentifier mismatch: got {bundle_id!r}, expected {expected_bundle_id!r}"
        )
    if expected_short_version and short_version != expected_short_version:
        raise ValueError(
            f"CFBundleShortVersionString mismatch: got {short_version!r}, expected {expected_short_version!r}"
        )
    if expected_build_version and build_version != expected_build_version:
        raise ValueError(
            f"CFBundleVersion mismatch: got {build_version!r}, expected {expected_build_version!r}"
        )
    if macho_minos is not None:
        if not MIN_OS_PATTERN.match(macho_minos):
            raise ValueError(f"Invalid Mach-O minos: {macho_minos!r}")
        if normalize_os_version(macho_minos) != normalize_os_version(min_os_version):
            raise ValueError(
                f"MinimumOSVersion ({min_os_version}) does not match Mach-O minos ({macho_minos})"
            )

    privacy = {
        key: value.strip()
        for key, value in sorted(plist.items())
        if isinstance(key, str)
        and key.startswith("NS")
        and key.endswith("UsageDescription")
        and isinstance(value, str)
        and value.strip()
    }

    metadata: dict[str, Any] = {
        "bundle_id": bundle_id,
        "short_version": short_version,
        "min_os_version": min_os_version,
        "entitlements": sorted(entitlements or []),
        "privacy": privacy,
    }
    if display_name:
        metadata["display_name"] = display_name
    return metadata


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--app", required=True, help="Path to built .app bundle")
    parser.add_argument("--output", required=True, help="Output JSON path")
    parser.add_argument("--expected-bundle-id")
    parser.add_argument("--expected-short-version")
    parser.add_argument("--expected-build-version")
    parser.add_argument(
        "--skip-macho",
        action="store_true",
        help="Skip otool/codesign checks (for non-macOS unit testing only)",
    )
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    app_path = Path(args.app)
    plist = extract_plist(app_path)
    executable = str(plist.get("CFBundleExecutable") or "").strip()
    if not executable:
        raise ValueError("Missing CFBundleExecutable in Info.plist")

    macho_minos = None if args.skip_macho else read_macho_minos(app_path, executable)
    entitlements = [] if args.skip_macho else read_entitlements(app_path)

    metadata = build_metadata(
        plist,
        macho_minos=macho_minos,
        entitlements=entitlements,
        expected_bundle_id=args.expected_bundle_id,
        expected_short_version=args.expected_short_version,
        expected_build_version=args.expected_build_version,
    )

    out_path = Path(args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(
        json.dumps(metadata, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"Extracted iOS metadata to {out_path}: {json.dumps(metadata, ensure_ascii=False)}")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main(sys.argv[1:]))
    except Exception as exc:
        print(f"::error::{exc}", file=sys.stderr)
        raise SystemExit(1)
