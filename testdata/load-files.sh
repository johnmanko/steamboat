#!/usr/bin/env bash
# Copy testdata/files.json onto the connected emulator.
set -euo pipefail
cd "$(dirname "$0")"
exec python3 ./load-files.py
