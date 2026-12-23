#!/usr/bin/env python3
"""Assemble an AltStore / SideStore source.json from a channel template and backend version records.

Keeps all iOS bundle IDs, store copy, icons, screenshots, and AltSource formatting inside the client
repository while treating the backend `version` table as the single source of truth for releases.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


MIN_OS_PATTERN = re.compile(r"^\d+(?:\.\d+){0,2}$")
ATX_HEADING_PATTERN = re.compile(r"^(#{1,6})\s+(.+?)\s*$")


def clean_markdown_changelog(raw: str) -> str:
    """Strip Markdown ATX heading markers and collapse excessive blank lines for plain-text readers."""
    normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
    lines: list[str] = []
    blank_run = 0

    for line in normalized.split("\n"):
        trimmed_end = line.rstrip()
        trimmed = trimmed_end.lstrip()
        if not trimmed:
            blank_run += 1
            if blank_run <= 1 and lines:
                lines.append("")
            continue
        blank_run = 0

        match = ATX_HEADING_PATTERN.match(trimmed)
        if match:
            lines.append(match.group(2).strip())
        else:
            lines.append(trimmed_end)

    while lines and not lines[-1]:
        lines.pop()
    return "\n".join(lines)


def format_iso8601_utc(raw: str) -> str:
    text = raw.strip()
    if text.endswith("Z"):
        text = text[:-1] + "+00:00"
    dt = datetime.fromisoformat(text)
    if dt.tzinfo is None:
        dt = dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def normalize_short_version(raw: str) -> str:
    trimmed = raw.strip()
    return trimmed[1:] if trimmed.startswith("v") else trimmed


def build_alt_source(
    template: dict[str, Any],
    rows: list[dict[str, Any]],
    *,
    source_url: str | None = None,
    max_versions: int = 10,
    expected_bundle_id: str | None = None,
    expected_short_version: str | None = None,
    expected_build_version: str | None = None,
    expected_download_url: str | None = None,
) -> dict[str, Any]:
    app_tpl = template.get("app")
    if not isinstance(app_tpl, dict):
        raise ValueError("Template must contain an 'app' object")

    bundle_id = str(app_tpl.get("bundleIdentifier") or "").strip()
    if not bundle_id:
        raise ValueError("Template app.bundleIdentifier must not be empty")
    if expected_bundle_id and bundle_id != expected_bundle_id:
        raise ValueError(
            f"Template bundleIdentifier {bundle_id!r} does not match expected {expected_bundle_id!r}"
        )

    final_source_url = (source_url or str(template.get("sourceURL") or "")).strip()
    if not final_source_url.startswith("https://"):
        raise ValueError(f"sourceURL must start with https://, got {final_source_url!r}")

    capped = max(1, min(int(max_versions), 20))
    seen: set[tuple[str, str]] = set()
    versions: list[dict[str, Any]] = []
    latest_permissions: dict[str, Any] = {"entitlements": [], "privacy": {}}

    for row in rows:
        if len(versions) >= capped:
            break
        if not isinstance(row, dict):
            continue
        meta = row.get("public_metadata")
        if not isinstance(meta, dict):
            continue
        if meta.get("bundle_id") != bundle_id:
            continue

        min_os_version = str(meta.get("min_os_version") or "").strip()
        if not MIN_OS_PATTERN.match(min_os_version):
            continue

        size = row.get("size")
        if not isinstance(size, int) or isinstance(size, bool) or size <= 0:
            continue

        download_url = str(row.get("url") or "").strip()
        if not download_url.startswith("https://"):
            continue

        meta_short = meta.get("short_version")
        if isinstance(meta_short, str) and meta_short.strip():
            short_version = meta_short.strip()
        else:
            short_version = normalize_short_version(str(row.get("version_name") or ""))
        if not short_version:
            continue

        build_version = str(row.get("version_number") or "").strip()
        if not build_version:
            continue

        key = (short_version, build_version)
        if key in seen:
            continue
        seen.add(key)

        if not versions:
            raw_ent = meta.get("entitlements")
            raw_priv = meta.get("privacy")
            entitlements = sorted(str(e) for e in raw_ent) if isinstance(raw_ent, list) else []
            privacy = (
                {str(k): str(v) for k, v in sorted(raw_priv.items())}
                if isinstance(raw_priv, dict)
                else {}
            )
            latest_permissions = {"entitlements": entitlements, "privacy": privacy}

        entry: dict[str, Any] = {
            "version": short_version,
            "buildVersion": build_version,
            "date": format_iso8601_utc(str(row.get("release_time") or "")),
            "localizedDescription": clean_markdown_changelog(str(row.get("changelog") or "")),
            "downloadURL": download_url,
            "size": size,
            "minOSVersion": min_os_version,
        }
        sha256 = row.get("sha256")
        if isinstance(sha256, str) and sha256.strip():
            entry["sha256"] = sha256.strip().lower()
        versions.append(entry)

    if not versions:
        raise ValueError(f"No valid versions with matching metadata found for bundle_id {bundle_id!r}")

    latest = versions[0]
    if expected_short_version and latest["version"] != expected_short_version:
        raise ValueError(
            f"Latest version mismatch: got {latest['version']!r}, expected {expected_short_version!r}"
        )
    if expected_build_version and latest["buildVersion"] != expected_build_version:
        raise ValueError(
            f"Latest buildVersion mismatch: got {latest['buildVersion']!r}, expected {expected_build_version!r}"
        )
    if expected_download_url and latest["downloadURL"] != expected_download_url:
        raise ValueError(
            f"Latest downloadURL mismatch: got {latest['downloadURL']!r}, expected {expected_download_url!r}"
        )

    app_entry = {
        "name": app_tpl["name"],
        "bundleIdentifier": bundle_id,
        "developerName": app_tpl["developerName"],
        "subtitle": app_tpl["subtitle"],
        "localizedDescription": app_tpl["localizedDescription"],
        "iconURL": app_tpl["iconURL"],
        "tintColor": app_tpl["tintColor"],
        "category": app_tpl["category"],
        # Mirrored from versions[0] for SideStore 0.6.x compatibility.
        "version": latest["version"],
        "versionDate": latest["date"],
        "versionDescription": latest["localizedDescription"],
        "downloadURL": latest["downloadURL"],
        "size": latest["size"],
        "minOSVersion": latest["minOSVersion"],
        "screenshotURLs": list(app_tpl["screenshotURLs"]),
        "versions": versions,
        "appPermissions": latest_permissions,
    }

    return {
        "name": template["name"],
        "identifier": template["identifier"],
        "subtitle": template["subtitle"],
        "description": template["description"],
        "iconURL": template["iconURL"],
        "website": template["website"],
        "tintColor": template["tintColor"],
        "sourceURL": final_source_url,
        "featuredApps": list(template.get("featuredApps") or [bundle_id]),
        "apps": [app_entry],
    }


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--template", required=True, help="Channel template JSON path")
    parser.add_argument("--versions-json", required=True, help="JSON response from /version/page")
    parser.add_argument("--output", required=True, help="Output source.json path")
    parser.add_argument("--source-url", help="Override sourceURL")
    parser.add_argument("--max-versions", type=int, default=10)
    parser.add_argument("--expected-bundle-id")
    parser.add_argument("--expected-short-version")
    parser.add_argument("--expected-build-version")
    parser.add_argument("--expected-download-url")
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    template = json.loads(Path(args.template).read_text(encoding="utf-8"))
    payload = json.loads(Path(args.versions_json).read_text(encoding="utf-8"))
    if isinstance(payload, dict):
        if not payload.get("ok"):
            raise ValueError(f"Backend returned ok=false: {payload.get('code')} {payload.get('msg')}")
        data = payload.get("data")
        if isinstance(data, dict):
            rows = data.get("data")
        else:
            rows = data
    else:
        rows = payload
    if not isinstance(rows, list):
        raise ValueError("Versions payload must contain a JSON array")

    source = build_alt_source(
        template,
        rows,
        source_url=args.source_url,
        max_versions=args.max_versions,
        expected_bundle_id=args.expected_bundle_id,
        expected_short_version=args.expected_short_version,
        expected_build_version=args.expected_build_version,
        expected_download_url=args.expected_download_url,
    )

    out_path = Path(args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(source, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote AltSource to {out_path} ({len(source['apps'][0]['versions'])} versions)")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main(sys.argv[1:]))
    except Exception as exc:
        print(f"::error::{exc}", file=sys.stderr)
        raise SystemExit(1)
