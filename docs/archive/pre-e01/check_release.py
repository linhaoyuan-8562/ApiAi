"""Validate release records and version metadata before a protected build."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def check(ref: str, version_code: str) -> None:
    config = (ROOT / "app/build.gradle.kts").read_text()
    version, = re.findall(r'versionName\s*=\s*"(\d+\.\d+\.\d+)"', config)
    code, = re.findall(r'versionCode\s*=\s*(\d+)', config)
    if ref != f"refs/tags/v{version}" or version_code != code or int(code) <= 2:
        raise SystemExit("Tag, Android versionCode or versionName is inconsistent.")
    records = json.loads((ROOT / "docs/release-gates.json").read_text())
    unmet = []
    for gate in (f"G{index}" for index in range(1, 8)):
        record = records.get(gate, {})
        if record.get("status") != "PASS" or not record.get("evidence"):
            unmet.append(gate)
    if unmet:
        raise SystemExit("Release gates incomplete: " + ", ".join(unmet))


if __name__ == "__main__":
    check(*sys.argv[1:])
