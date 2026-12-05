#!/usr/bin/env python3
"""Update a pull request body with the generated app changelog block."""

from __future__ import annotations

import json
import os
import urllib.request
from pathlib import Path

START = "<!-- KMPWINGET_CHANGELOG_START -->"
END = "<!-- KMPWINGET_CHANGELOG_END -->"


def request(method: str, url: str, token: str, payload: dict | None = None) -> dict:
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("X-GitHub-Api-Version", "2022-11-28")
    req.add_header("User-Agent", "kmp-winget-pr-changelog")
    if data is not None:
        req.add_header("Content-Type", "application/json")
    with urllib.request.urlopen(req) as response:
        return json.loads(response.read().decode("utf-8"))


def main() -> int:
    token = os.environ["GITHUB_TOKEN"]
    repository = os.environ["GITHUB_REPOSITORY"]
    number = os.environ["PR_NUMBER"]
    metadata = json.loads(Path("changelog.json").read_text(encoding="utf-8"))
    version = metadata["version"]
    changelog = metadata["changelog_markdown"].strip()

    block = f"{START}\n## Version {version}\n\n{changelog}\n{END}"
    url = f"https://api.github.com/repos/{repository}/pulls/{number}"
    current = request("GET", url, token)
    body = current.get("body") or ""

    if START in body and END in body:
        before, rest = body.split(START, 1)
        _, after = rest.split(END, 1)
        updated = f"{before}{block}{after}"
    else:
        updated = f"{body.rstrip()}\n\n---\n{block}\n" if body.strip() else block

    request("PATCH", url, token, {"body": updated})
    print(f"Updated PR #{number} with version {version} changelog.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
