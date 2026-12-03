#!/bin/sh
# LabsWill Launcher: Python 3, no JDK/SDK required. Keeps all platform safety checks in one implementation.
set -eu
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
exec python3 "$SCRIPT_DIR/update.py" "$@"
