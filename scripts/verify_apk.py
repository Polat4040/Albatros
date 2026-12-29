#!/usr/bin/env python3
"""Structural checks for the generated Android APK (not a runtime test)."""
from __future__ import annotations

import hashlib
import sys
import zipfile
from pathlib import Path


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: verify_apk.py PATH_TO_APK", file=sys.stderr)
        return 2

    apk = Path(sys.argv[1])
    if not apk.is_file() or apk.stat().st_size == 0:
        raise SystemExit(f"APK missing or empty: {apk}")

    with zipfile.ZipFile(apk) as archive:
        bad_member = archive.testzip()
        if bad_member:
            raise SystemExit(f"Corrupt APK member: {bad_member}")

        names = set(archive.namelist())
        required = {"AndroidManifest.xml", "classes.dex"}
        missing = sorted(required - names)
        if missing:
            raise SystemExit(f"APK is missing required entries: {', '.join(missing)}")

        dex_files = sorted(
            name for name in names
            if name == "classes.dex"
            or (name.startswith("classes") and name.endswith(".dex"))
        )
        if not dex_files:
            raise SystemExit("No DEX bytecode found")

    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    print(f"APK structural verification passed: {apk}")
    print(f"Size: {apk.stat().st_size} bytes")
    print(f"DEX files: {', '.join(dex_files)}")
    print(f"SHA-256: {digest}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
