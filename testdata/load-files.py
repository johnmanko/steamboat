#!/usr/bin/env python3
"""Copy testdata/files.json onto the emulator as downloadable files.

Audio and video land in Download/Steamboat and are registered with MediaStore,
so the message file picker can open them. Running this again skips names
already there. A connected phone is left alone.
"""

import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
CATALOG = ROOT / "files.json"
REMOTE_DIR = "/sdcard/Download/Steamboat"


def adb(*args: str, check: bool = True) -> str:
    result = subprocess.run(["adb", *args], text=True, capture_output=True)
    if check and result.returncode != 0:
        detail = (result.stderr or result.stdout).strip()
        raise SystemExit(f"adb {' '.join(args)} failed: {detail}")
    return result.stdout


def emulator() -> str:
    listed = adb("devices")
    serials = [line.split()[0] for line in listed.splitlines() if "\tdevice" in line]
    emulators = [serial for serial in serials if serial.startswith("emulator-")]
    if len(emulators) == 1:
        return emulators[0]
    if len(emulators) > 1:
        raise SystemExit("More than one emulator is connected. Leave one running and try again.")
    raise SystemExit("No emulator is connected. Start one, then run this again.")


def present(serial: str) -> set[str]:
    raw = adb("-s", serial, "shell", "ls", REMOTE_DIR, check=False)
    return {line.strip() for line in raw.splitlines() if line.strip() and not line.startswith("ls:")}


def main() -> None:
    serial = emulator()
    catalog = json.loads(CATALOG.read_text())
    names = present(serial)
    adb("-s", serial, "shell", "mkdir", "-p", REMOTE_DIR)
    added = 0
    for item in catalog["files"]:
        source = (ROOT / item["file"]).resolve()
        if not source.is_file():
            raise SystemExit(f"Missing file {source}")
        name = item["name"]
        if name in names:
            continue
        adb("-s", serial, "push", str(source), f"{REMOTE_DIR}/{name}")
        added += 1
    adb(
        "-s",
        serial,
        "shell",
        "content",
        "call",
        "--uri",
        "content://media",
        "--method",
        "scan_volume",
        "--arg",
        "external_primary",
    )
    print(
        f"Applied files.json on {serial}: {len(catalog['files'])} files "
        f"({added} new) in {REMOTE_DIR}."
    )


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        sys.exit(1)
