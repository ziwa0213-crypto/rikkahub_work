#!/usr/bin/env bash
# Run manually inside the bound Linux workspace.
set -euo pipefail
cd /workspace/.rikkahub/mingli
venv=/workspace/.rikkahub/venv
if ! command -v python3 >/dev/null || ! command -v g++ >/dev/null ||
   ! python3 -c 'import pathlib,sysconfig; assert pathlib.Path(sysconfig.get_path("include"),"Python.h").is_file()' 2>/dev/null; then
  apt-get update
  apt-get install -y python3 python3-venv python3-dev python3-pip build-essential ca-certificates
fi
if [ ! -x "$venv/bin/python" ]; then
  python3 -m venv "$venv"
fi
python="$venv/bin/python"
"$python" -I -m pip install -r mingli-requirements.txt
"$python" -I - <<'PY'
# Use the actual Plus distributions, not packages with similar names.
import hashlib
from pathlib import Path
import shutil
import subprocess
import sys
import sysconfig
import tarfile
import tempfile
import urllib.request

base = "https://raw.githubusercontent.com/heikeyangle-code/rikkahub-plus/a2cab03cc27641dff8888590f2397f8bf2304d97/app/offline_pkgs/"
files = {
    "arcanite-unified.tar.gz": "661c3224eb338f89de4f6dd81587b51f9ab40bf230729f59f51af30e437756f8",
    "pyjhora-4.8.7.tar.gz": "a000d637fb0622fd5abc20973fe0d57b383d5844f6ce7b720632cf31bcca4494",
    "flatlib-0.2.3-py3-none-any.whl": "1851d33c74663e598e898c2b0b8795b3c1cf6e82f19d5e714f71d5d40af0b41f",
    "stellium-0.22.0-py3-none-any.whl": "ba8886a2d1414718a5bcd12fc92a7088375844e4bf7c11a7cf542c552b6f50b5",
}
site = Path(sysconfig.get_path("purelib"))
with tempfile.TemporaryDirectory() as directory:
    for name, digest in files.items():
        target = Path(directory, name)
        with urllib.request.urlopen(base + name, timeout=90) as response:
            data = response.read(32 * 1024 * 1024)
        if hashlib.sha256(data).hexdigest() != digest:
            raise RuntimeError("Checksum mismatch: " + name)
        target.write_bytes(data)
    subprocess.run([sys.executable, "-I", "-m", "pip", "install", "--no-deps", "--force-reinstall",
                    *[str(Path(directory, name)) for name in files]], check=True)
    # PyJHora's wheel builder omits language and ephemeris files.
    with tarfile.open(Path(directory, "pyjhora-4.8.7.tar.gz")) as pkg:
        for member in pkg:
            parts = Path(member.name).parts
            if (not member.isfile() or parts[:3] not in [
                    ("pyjhora-4.8.7", "jhora", "lang"), ("pyjhora-4.8.7", "jhora", "data")]):
                continue
            target = site.joinpath(*parts[1:]).resolve()
            target.relative_to(site.resolve())
            target.parent.mkdir(parents=True, exist_ok=True)
            with pkg.extractfile(member) as src, target.open("wb") as dst:
                shutil.copyfileobj(src, dst)
# Restore the public entry point absent in the PyPI wheel.
init = site / "ichingshifa" / "__init__.py"
if not init.read_text().strip():
    init.write_text("from .ichingshifa import Iching\n")
from ichingshifa import Iching
from jhora import utils
import arcanite, flatlib, stellium, swisseph, lunar_python, cnlunar, bidict, colorama
print("Mingli dependencies: OK")
PY
