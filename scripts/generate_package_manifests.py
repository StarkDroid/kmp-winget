#!/usr/bin/env python3
"""Generate WinGet and Scoop manifests for a published GitHub release.

The GitHub release API exposes a SHA-256 digest for every uploaded asset, so this
script never has to download the installers. If a digest is missing (older
releases), the asset is downloaded and hashed in a temporary file.

Examples:
    python scripts/generate_package_manifests.py --version 2.3.0
    python scripts/generate_package_manifests.py --version 2.3.0 \
        --scoop-bucket-dir ../scoop-bucket

Only the Python standard library is required.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

REPO = "StarkDroid/kmp-winget"
PUBLISHER = "Trishiraj"
PACKAGE = "KMPWinGet"
PACKAGE_IDENTIFIER = f"{PUBLISHER}.{PACKAGE}"
SCOOP_ID = "kmpwinget"
HOMEPAGE = "https://starkdroid.github.io/kmp-winget/"
MANIFEST_VERSION = "1.28.0"
LICENSE = "AGPL-3.0-only"
LICENSE_URL = f"https://github.com/{REPO}/blob/main/LICENSE"
MIN_OS = "10.0.17763.0"

SHORT_DESCRIPTION = (
    "A fast, native WinGet GUI for Windows with app updates, driver updates and cleanup."
)
DESCRIPTION = """\
KMP WinGet Package Manager is a modern desktop GUI for WinGet built with Kotlin
Multiplatform and Compose. It combines the WinGet CLI with native Win32 APIs so
you can install and upgrade apps, resolve Windows Update driver packages, clean
up leftover app data and empty folders, and monitor CPU, RAM, GPU and storage
from one fast, native Windows app. Local EXE and MSI installs are matched against
the WinGet catalogue, and the uninstall flow can remove matching app data and
force-remove stubborn packages."""


def fail(message: str) -> "NoReturn":
    print(f"error: {message}", file=sys.stderr)
    raise SystemExit(1)


def api_get(url: str) -> Any:
    request = urllib.request.Request(
        url,
        headers={
            "Accept": "application/vnd.github+json",
            "User-Agent": "kmpwinget-manifest-generator",
            "X-GitHub-Api-Version": "2022-11-28",
        },
    )
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if token:
        request.add_header("Authorization", f"Bearer {token}")

    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        detail = error.read().decode("utf-8", "replace")
        fail(f"GitHub API returned {error.code} for {url}: {detail}")
    except urllib.error.URLError as error:
        fail(f"Could not reach the GitHub API: {error.reason}")


def sha256_of_url(url: str) -> str:
    digest = hashlib.sha256()
    with tempfile.NamedTemporaryFile(delete=False) as tmp:
        tmp_path = Path(tmp.name)
    try:
        request = urllib.request.Request(url, headers={"User-Agent": "kmpwinget-manifest-generator"})
        with urllib.request.urlopen(request, timeout=120) as response, tmp_path.open("wb") as target:
            while True:
                chunk = response.read(1024 * 1024)
                if not chunk:
                    break
                digest.update(chunk)
                target.write(chunk)
        return digest.hexdigest().upper()
    finally:
        tmp_path.unlink(missing_ok=True)


def asset_hash(asset: dict[str, Any]) -> str:
    digest = (asset.get("digest") or "").strip()
    if digest.lower().startswith("sha256:"):
        value = digest.split(":", 1)[1]
        if re.fullmatch(r"[0-9a-fA-F]{64}", value):
            return value.upper()

    print(f"  digest missing for {asset['name']}; downloading to hash it", file=sys.stderr)
    return sha256_of_url(asset["browser_download_url"])


def find_asset(release: dict[str, Any], suffix: str) -> dict[str, Any] | None:
    for asset in release.get("assets", []):
        if asset["name"].endswith(suffix):
            return asset
    return None


def write_text(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8", newline="\n")
    print(f"  wrote {path}")


def winget_version_manifest(version: str) -> str:
    return f"""\
# yaml-language-server: $schema=https://aka.ms/winget-manifest.version.{MANIFEST_VERSION}.schema.json

PackageIdentifier: {PACKAGE_IDENTIFIER}
PackageVersion: {version}
DefaultLocale: en-US
ManifestType: version
ManifestVersion: {MANIFEST_VERSION}
"""


def winget_locale_manifest(version: str) -> str:
    return f"""\
# yaml-language-server: $schema=https://aka.ms/winget-manifest.defaultLocale.{MANIFEST_VERSION}.schema.json

PackageIdentifier: {PACKAGE_IDENTIFIER}
PackageVersion: {version}
PackageLocale: en-US
Publisher: {PUBLISHER}
PublisherUrl: https://github.com/StarkDroid
PublisherSupportUrl: https://github.com/{REPO}/issues
Author: {PUBLISHER}
PackageName: KMP WinGet Package Manager
PackageUrl: https://github.com/{REPO}
License: {LICENSE}
LicenseUrl: {LICENSE_URL}
Copyright: Copyright (c) 2024-2026 {PUBLISHER}
ShortDescription: {SHORT_DESCRIPTION}
Description: |-
{chr(10).join('  ' + line if line else '' for line in DESCRIPTION.splitlines())}
Moniker: {SCOOP_ID}
Tags:
  - package-manager
  - winget
  - windows
  - gui
  - kotlin
  - compose
  - drivers
  - cleanup
ReleaseNotesUrl: https://github.com/{REPO}/releases/tag/{version}
ManifestType: defaultLocale
ManifestVersion: {MANIFEST_VERSION}
"""


def winget_installer_manifest(
    version: str,
    msi: dict[str, Any] | None,
    product_code: str | None,
) -> str:
    # WinGet installs the MSI. The .exe is a jpackage/WiX wrapper of the same
    # payload, so listing it as a second installer only creates ambiguous
    # upgrade and uninstall detection. Direct downloads still offer the .exe.
    if not msi:
        fail("release has no .msi installer asset")

    hash_value = asset_hash(msi)
    product_line = f"    ProductCode: '{product_code}'\n" if product_code else ""
    installers_block = f"""\
  - Architecture: x64
    InstallerUrl: {msi['browser_download_url']}
    InstallerSha256: {hash_value}
    InstallerType: wix
{product_line}""".rstrip()

    apps_entries = f"""\
AppsAndFeaturesEntries:
  - DisplayName: kmpwinget
    Publisher: {PUBLISHER}
    DisplayVersion: {version}
"""
    if product_code:
        apps_entries += f"    ProductCode: '{product_code}'\n"

    return f"""\
# yaml-language-server: $schema=https://aka.ms/winget-manifest.installer.{MANIFEST_VERSION}.schema.json

PackageIdentifier: {PACKAGE_IDENTIFIER}
PackageVersion: {version}
Platform:
  - Windows.Desktop
MinimumOSVersion: {MIN_OS}
InstallerType: wix
Scope: machine
InstallModes:
  - interactive
  - silent
  - silentWithProgress
UpgradeBehavior: install
{apps_entries}Installers:
{installers_block}
ManifestType: installer
ManifestVersion: {MANIFEST_VERSION}
"""


def scoop_manifest(version: str, portable: dict[str, Any]) -> dict[str, Any]:
    return {
        "$schema": "https://raw.githubusercontent.com/ScoopInstaller/Scoop/master/schema.json",
        "version": version,
        "description": SHORT_DESCRIPTION,
        "homepage": HOMEPAGE,
        "license": LICENSE,
        "architecture": {
            "64bit": {
                "url": portable["browser_download_url"],
                "hash": asset_hash(portable),
            }
        },
        "bin": "kmpwinget.exe",
        "shortcuts": [["kmpwinget.exe", "KMP WinGet Package Manager"]],
        "checkver": {"github": f"https://github.com/{REPO}"},
        "autoupdate": {
            "architecture": {
                "64bit": {
                    "url": (
                        f"https://github.com/{REPO}/releases/download/$version/"
                        f"kmpwinget-$version-portable.zip"
                    )
                }
            }
        },
    }


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--version", required=True, help="Release tag, for example 2.3.0")
    parser.add_argument("--repo", default=REPO, help=f"GitHub repository (default: {REPO})")
    parser.add_argument("--output", default="packaging", type=Path, help="Output directory (default: packaging)")
    parser.add_argument("--product-code", default=None, help="Optional MSI ProductCode for ARP matching")
    parser.add_argument(
        "--scoop-bucket-dir",
        default=None,
        type=Path,
        help="Optional Scoop bucket checkout; writes <bucket>/bucket/kmpwinget.json",
    )
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    version = args.version.strip().lstrip("v")
    if not re.fullmatch(r"\d+\.\d+\.\d+", version):
        fail(f"'{version}' is not a numeric major.minor.patch version")

    print(f"Fetching release {version} from {args.repo} ...")
    release = api_get(f"https://api.github.com/repos/{args.repo}/releases/tags/{version}")

    msi = find_asset(release, ".msi")
    portable = find_asset(release, "-portable.zip")

    if not portable:
        fail("release has no *-portable.zip asset; add the portable build to the release workflow")

    winget_dir = args.output / "winget" / PUBLISHER / PACKAGE / version
    write_text(winget_dir / f"{PACKAGE_IDENTIFIER}.yaml", winget_version_manifest(version))
    write_text(
        winget_dir / f"{PACKAGE_IDENTIFIER}.installer.yaml",
        winget_installer_manifest(version, msi, args.product_code),
    )
    write_text(
        winget_dir / f"{PACKAGE_IDENTIFIER}.locale.en-US.yaml",
        winget_locale_manifest(version),
    )

    scoop_file = args.output / "scoop" / f"{SCOOP_ID}.json"
    write_text(scoop_file, json.dumps(scoop_manifest(version, portable), indent=2) + "\n")

    if args.scoop_bucket_dir:
        bucket_copy = args.scoop_bucket_dir / "bucket" / f"{SCOOP_ID}.json"
        write_text(bucket_copy, scoop_file.read_text(encoding="utf-8"))

    print("")
    print(f"WinGet package: {PACKAGE_IDENTIFIER} {version}")
    print(f"Scoop package:  {SCOOP_ID} {version}")
    print("")
    print("Next steps:")
    print(f"  winget validate --manifest {winget_dir}")
    print("  Copy the WinGet folder into a microsoft/winget-pkgs fork and open a PR.")
    print("  Commit the Scoop manifest to your bucket repository.")


if __name__ == "__main__":
    main()
