#!/usr/bin/env python3
"""Generate THIRD-PARTY-NOTICES.md from the AboutLibraries export.

Usage:
    ./gradlew :app:exportLibraryDefinitionsRelease -PaboutLibraries.outputFile=aboutlibraries/aboutlibraries.json
    python tools/generate_notices.py
"""

from __future__ import annotations

import json
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "app" / "aboutlibraries" / "aboutlibraries.json"
TARGET = ROOT / "THIRD-PARTY-NOTICES.md"


def developer(lib: dict) -> str:
    names = [dev.get("name", "").strip() for dev in lib.get("developers", []) if dev.get("name")]
    names = [name for name in names if name]
    if names:
        return ", ".join(names)
    organization = lib.get("organization") or {}
    return organization.get("name", "").strip() or "—"


def escape(text: str) -> str:
    return text.replace("|", "\\|").replace("\n", " ").strip()


def main() -> int:
    if not SOURCE.exists():
        print(f"missing {SOURCE}; run the exportLibraryDefinitionsRelease task first", file=sys.stderr)
        return 1

    data = json.loads(SOURCE.read_text(encoding="utf-8"))
    libraries = sorted(data.get("libraries", []), key=lambda lib: lib.get("uniqueId", "").lower())
    counts = Counter(license_id for lib in libraries for license_id in lib.get("licenses", []))

    lines = [
        "# Third-Party Notices",
        "",
        "DS Balance (the \"App\") is licensed under the Apache License, Version 2.0 (see [LICENSE](LICENSE)).",
        "The App includes the following third-party open-source components. Each component remains",
        "under its own license; copyright and other rights belong to the respective authors.",
        "",
        "This file is generated from `app/aboutlibraries/aboutlibraries.json` by",
        "`tools/generate_notices.py`. Do not edit it by hand.",
        "",
        "## Summary",
        "",
        f"- Total components: {len(libraries)}",
    ]
    for license_id, count in sorted(counts.items()):
        lines.append(f"- {license_id}: {count} component(s)")

    lines += [
        "",
        "License texts, including the full Apache License 2.0 and BSD 3-Clause texts, are bundled in",
        "the App and shown under **Settings → About → Open-source licenses**.",
        "",
        "## Components",
        "",
        "| Component | Version | Developer | License | Link |",
        "| --- | --- | --- | --- | --- |",
    ]

    for lib in libraries:
        name = escape(lib.get("name") or lib.get("uniqueId", ""))
        component_id = escape(lib.get("uniqueId", ""))
        label = f"{name} (`{component_id}`)" if name and name != component_id else f"`{component_id}`"
        version = escape(lib.get("artifactVersion", "") or "—")
        licenses = ", ".join(lib.get("licenses", [])) or "See project"
        website = (lib.get("website") or "").strip()
        link = f"[{website}]({website})" if website else "—"
        lines.append(f"| {label} | {version} | {escape(developer(lib))} | {licenses} | {link} |")

    lines += [
        "",
        "## Notes",
        "",
        "- AndroidX / Jetpack, Kotlin, Kotlin Coroutines, kotlinx.serialization, OkHttp, Retrofit, Room,",
        "  DataStore, AboutLibraries and other Apache-2.0 components are distributed under the",
        "  Apache License 2.0.",
        "- `androidx.datastore:datastore-preferences-external-protobuf` is distributed under the",
        "  BSD 3-Clause License.",
        "- This list is limited to components bundled in the release build; test-only dependencies are",
        "  not redistributed with the App.",
        "- DS Balance is an unofficial project and is not affiliated with, endorsed by, or sponsored by",
        "  DeepSeek. See [NOTICE](NOTICE) and the in-app disclaimer.",
        "",
    ]

    TARGET.write_text("\n".join(lines), encoding="utf-8")
    print(f"wrote {TARGET.relative_to(ROOT)} with {len(libraries)} components")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
