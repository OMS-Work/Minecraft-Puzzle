#!/usr/bin/env python3
# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#
#
# Commercial license: see COMMERCIAL.md.
# WIP / experimental: this project is incomplete; do not use for daily play.
"""Fetch third-party runtime/compile jars into libs/ (jars are not stored in the repository)."""
from __future__ import annotations

import hashlib
import sys
import tempfile
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LIBS = ROOT / "libs"

MAVEN_CENTRAL = "https://repo1.maven.org/maven2"
FABRIC_MAVEN = "https://maven.fabricmc.net"

# (output file name, candidate URLs, sha256)
LIBS_FILES = [
    ("asm-9.8.jar", [f"{MAVEN_CENTRAL}/org/ow2/asm/asm/9.8/asm-9.8.jar"], "876eab6a83daecad5ca67eb9fcabb063c97b5aeb8cf1fca7a989ecde17522051"),
    ("asm-analysis-9.8.jar", [f"{MAVEN_CENTRAL}/org/ow2/asm/asm-analysis/9.8/asm-analysis-9.8.jar"], "e640732fbcd3c6271925a504f125e38384688f4dfbbf92c8622dfcee0d09edb9"),
    ("asm-commons-9.8.jar", [f"{MAVEN_CENTRAL}/org/ow2/asm/asm-commons/9.8/asm-commons-9.8.jar"], "3301a1c1cb4c59fcc5292648dac1d7c5aed4c0f067dfbe88873b8cdfe77404f4"),
    ("asm-tree-9.8.jar", [f"{MAVEN_CENTRAL}/org/ow2/asm/asm-tree/9.8/asm-tree-9.8.jar"], "14b7880cb7c85eed101e2710432fc3ffb83275532a6a894dc4c4095d49ad59f1"),
    ("asm-util-9.8.jar", [f"{MAVEN_CENTRAL}/org/ow2/asm/asm-util/9.8/asm-util-9.8.jar"], "8ba0460ecb28fd0e2980e5f3ef3433a513a457bc077f81a53bdc75b587a08d15"),
    ("gson-2.10.1.jar", [f"{MAVEN_CENTRAL}/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"], "4241c14a7727c34feea6507ec801318a3d4a90f070e4525681079fb94ee4c593"),
    ("mapping-io-0.5.0.jar", [f"{FABRIC_MAVEN}/net/fabricmc/mapping-io/0.5.0/mapping-io-0.5.0.jar"], "dab51e9a612160441c3ed420267a4e3c647d0c5d10ffe246a7687608c958e2d1"),
    ("mixinextras-fabric-0.4.1.jar", [f"{FABRIC_MAVEN}/io/github/llamalad7/mixinextras-fabric/0.4.1/mixinextras-fabric-0.4.1.jar"], "bb7042dd915cad67dc7c2ad0a4c0eabe6e097123785d7877beded6e0700f92ef"),
    ("nightconfig-core-3.8.1.jar", [f"{MAVEN_CENTRAL}/com/electronwill/night-config/core/3.8.1/core-3.8.1.jar"], "831144d6c417671360ed240c4ebf51147b8b54f2df126f08f71835bdcda3a1f3"),
    ("nightconfig-json-3.8.1.jar", [f"{MAVEN_CENTRAL}/com/electronwill/night-config/json/3.8.1/json-3.8.1.jar"], "1467a9db75e89945c60b0666577c11242260ed2bf60ff0956e6fee46ce80e337"),
    ("nightconfig-toml-3.8.1.jar", [f"{MAVEN_CENTRAL}/com/electronwill/night-config/toml/3.8.1/toml-3.8.1.jar"], "3c782b62bc6a1cc49967696a475f10f709ad385784cd9bb4ec882350cc4efbeb"),
    ("nightconfig-yaml-3.8.1.jar", [f"{MAVEN_CENTRAL}/com/electronwill/night-config/yaml/3.8.1/yaml-3.8.1.jar"], "9569d1af6b5f4ebaa399465de7616a335e7f3e019ccba6034234797e68ca8fa2"),
    ("sponge-mixin-0.8.7.jar", [f"{FABRIC_MAVEN}/net/fabricmc/sponge-mixin/0.17.3+mixin.0.8.7/sponge-mixin-0.17.3+mixin.0.8.7.jar"], "9e90efec71d2bad5b96c9089f019d14a8603227d3c5f408d12f53fae89d99d41"),
    ("tiny-remapper-0.10.4.jar", [f"{FABRIC_MAVEN}/net/fabricmc/tiny-remapper/0.10.4/tiny-remapper-0.10.4.jar"], "d69adb35b71a68b6ec0ffc7869a79ab0a88e10d91b2ce2af518bdd2bc06e91ea"),
    ("typetools-0.6.3.jar", [f"{MAVEN_CENTRAL}/net/jodah/typetools/0.6.3/typetools-0.6.3.jar"], "408300867804be05d1083cc0287dd3a21295a9e76090e288013ba5a4182dc96d"),
]


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def download(url: str, target: Path) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen(url, timeout=60) as response, tempfile.NamedTemporaryFile(dir=target.parent, delete=False) as tmp:
        tmp.write(response.read())
        temp_path = Path(tmp.name)
    temp_path.replace(target)


def main() -> int:
    LIBS.mkdir(parents=True, exist_ok=True)
    for name, urls, expected in LIBS_FILES:
        target = LIBS / name
        if target.is_file() and sha256(target) == expected:
            print(f"[ok] {name}")
            continue
        last_error: Exception | None = None
        for url in urls:
            try:
                print(f"[fetch] {name} <- {url}")
                download(url, target)
                actual = sha256(target)
                if actual != expected:
                    target.unlink(missing_ok=True)
                    raise RuntimeError(f"sha256 mismatch for {name}: got {actual}, expected {expected}")
                break
            except Exception as exc:  # try the next mirror
                last_error = exc
                print(f"[warn] {url}: {exc}", file=sys.stderr)
        else:
            print(f"error: failed to fetch {name}: {last_error}", file=sys.stderr)
            return 1
    print(f"all {len(LIBS_FILES)} jars ready in {LIBS}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
