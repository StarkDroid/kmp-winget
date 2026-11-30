#!/usr/bin/env python3
"""Generate the shared version and changelog used by the app, PRs, and releases."""

from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
from pathlib import Path


def git(*args: str, cwd: Path) -> str:
    return subprocess.check_output(["git", *args], cwd=cwd, text=True, encoding="utf-8").strip()


def semver_tuple(value: str) -> tuple[int, int, int]:
    clean = value.strip().lstrip("v")
    parts = re.findall(r"\d+", clean)
    numbers = [int(part) for part in parts[:3]]
    while len(numbers) < 3:
        numbers.append(0)
    return tuple(numbers)  # type: ignore[return-value]


def latest_tag(repo: Path) -> str | None:
    tags = git("tag", "--sort=-v:refname", cwd=repo).splitlines()
    for tag in tags:
        if re.fullmatch(r"v?\d+\.\d+\.\d+", tag.strip()):
            return tag.strip()
    return None


def classify(message: str) -> str:
    if re.match(r"^(Add|Implement|Support|Create|Introduce)\b", message) or re.match(
        r"^feat(\(.+\))?:", message
    ):
        return "features"
    if re.match(r"^(Fix|Resolve|Correct)\b", message) or re.match(r"^fix(\(.+\))?:", message):
        return "fixes"
    if re.match(
        r"^(Update|Upgrade|Refactor|Enhance|Improve|Clean|Optimize|Modernize|Rename|Move|Replace|Remove|Bump|Migrate)\b",
        message,
    ) or re.match(r"^(refactor|perf|chore|build|ci|style|test)(\(.+\))?:", message):
        return "improvements"
    return "improvements"


def collect_commits(repo: Path, base: str | None, head: str) -> list[str]:
    revision = f"{base}..{head}" if base else head
    output = git("log", revision, "--pretty=format:%s", cwd=repo)
    commits: list[str] = []
    for raw in output.splitlines():
        message = raw.strip()
        if not message:
            continue
        if message.startswith("Bump version"):
            continue
        if message.startswith(("Reapply ", "Revert ", "Merge ")):
            continue
        commits.append(message)
    return commits


def build_changelog(commits: list[str]) -> str:
    groups = {"features": [], "improvements": [], "fixes": []}
    for commit in commits:
        groups[classify(commit)].append(commit)

    lines = ["## What's Changed", ""]
    if groups["features"]:
        lines.append("### ✨ Features")
        lines.extend(f"- ✨ {item}" for item in groups["features"])
        lines.append("")
    if groups["improvements"]:
        lines.append("### ⚡ Improvements")
        lines.extend(f"- ⚡ {item}" for item in groups["improvements"])
        lines.append("")
    if groups["fixes"]:
        lines.append("### 🐛 Fixes")
        lines.extend(f"- 🐛 {item}" for item in groups["fixes"])
        lines.append("")
    if len(commits) == 0:
        lines.append("- 🔹 Maintenance release.")
        lines.append("")
    return "\n".join(lines).strip()


def compute_version(current: str, base: str | None, commits: list[str]) -> str:
    if base is None:
        return current
    if semver_tuple(current) > semver_tuple(base):
        return current

    major, minor, patch = semver_tuple(base)
    if any(
        re.match(r"^[a-zA-Z]+(\(.+\))?!:", message)
        or "BREAKING CHANGE" in message
        or "BREAKING-CHANGE" in message
        for message in commits
    ):
        return f"{major + 1}.0.0"
    if any(classify(message) == "features" for message in commits):
        return f"{major}.{minor + 1}.0"
    return f"{major}.{minor}.{patch + 1}"


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", required=True, help="Fallback/current app version")
    parser.add_argument("--head", default="HEAD")
    parser.add_argument("--base")
    parser.add_argument("--output", help="Optional JSON output path")
    args = parser.parse_args()

    repo = Path(git("rev-parse", "--show-toplevel", cwd=Path.cwd()))
    base = args.base or latest_tag(repo)
    commits = collect_commits(repo, base, args.head)
    version = compute_version(args.version, base, commits)
    changelog = build_changelog(commits)

    payload = {
        "version": version,
        "base_version": base,
        "changelog_markdown": changelog,
        "commit_count": len(commits),
    }
    encoded = json.dumps(payload, indent=2, ensure_ascii=False)

    if args.output:
        Path(args.output).write_text(encoded + "\n", encoding="utf-8")
    else:
        print(encoded)
    return 0


if __name__ == "__main__":
    sys.exit(main())
