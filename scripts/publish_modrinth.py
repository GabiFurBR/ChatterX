#!/usr/bin/env python3
"""Publishes the ChatterX JAR of the current version to Modrinth.

Dry run (default, publishes nothing):  python scripts/publish_modrinth.py
Publish:                               python scripts/publish_modrinth.py --publish

Publishing needs the MODRINTH_TOKEN environment variable (scope: "Create versions").
A version already on Modrinth is skipped, so it is safe to run again.
"""
import argparse
import json
import os
import re
import sys
import urllib.request
import uuid
from pathlib import Path

API = "https://api.modrinth.com/v2"
SLUG = "chatterx"
LOADERS = ["bukkit", "spigot", "paper", "purpur", "folia", "velocity", "bungeecord", "waterfall"]
OLDEST_MINECRAFT = "1.17.1"  # api-version of plugin.yml
ROOT = Path(__file__).resolve().parent.parent


def request(path, data=None, headers=None):
    auth = {"Authorization": os.environ["MODRINTH_TOKEN"].strip()} if os.environ.get("MODRINTH_TOKEN", "").strip() else {}
    req = urllib.request.Request(API + path, data=data, headers={"User-Agent": "chatterx-release-script", **auth, **(headers or {})})
    with urllib.request.urlopen(req, timeout=120) as response:
        return json.load(response)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--publish", action="store_true", help="really publish instead of a dry run")
    args = parser.parse_args()
    token = os.environ.get("MODRINTH_TOKEN", "").strip()
    if args.publish and not token:
        sys.exit("MODRINTH_TOKEN is not set.")

    version = re.search(r"^plugin_version=(.+)$", (ROOT / "gradle.properties").read_text("utf-8"), re.M).group(1).strip()
    changelog = (ROOT / f"docs/releases/CHANGELOG_{version}.md").read_text("utf-8")
    jar = ROOT / f"target/ChatterX-{version}.jar"
    if not jar.is_file():
        sys.exit(f"Missing {jar}. Run the Gradle build first.")

    project = request(f"/project/{SLUG}")
    if any(v["version_number"] == version for v in request(f"/project/{SLUG}/version")):
        print(f"SKIP     ChatterX {version} is already on Modrinth")
        return
    releases = [v["version"] for v in request("/tag/game_version") if v["version_type"] == "release"]
    minecraft = releases[: releases.index(OLDEST_MINECRAFT) + 1]
    label = f"{jar.name} [{', '.join(LOADERS)}] Minecraft {minecraft[-1]} - {minecraft[0]}"
    if not args.publish:
        print(f"DRY RUN  {label}, {jar.stat().st_size // 1024} KiB, changelog {len(changelog)} characters")
        return

    metadata = {
        "project_id": project["id"], "name": f"ChatterX {version}", "version_number": version,
        "changelog": changelog, "dependencies": [], "game_versions": minecraft,
        "version_type": "release", "loaders": LOADERS, "featured": True,
        "status": "listed", "file_parts": ["file"], "primary_file": "file",
    }
    boundary = uuid.uuid4().hex
    body = b"".join([
        f'--{boundary}\r\nContent-Disposition: form-data; name="data"\r\nContent-Type: application/json\r\n\r\n{json.dumps(metadata)}\r\n'.encode(),
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{jar.name}"\r\nContent-Type: application/java-archive\r\n\r\n'.encode(),
        jar.read_bytes(), f"\r\n--{boundary}--\r\n".encode(),
    ])
    result = request("/version", body, {"Authorization": token, "Content-Type": f"multipart/form-data; boundary={boundary}"})
    print(f"PUBLISHED {label}: https://modrinth.com/plugin/{SLUG}/version/{result['id']}")


if __name__ == "__main__":
    main()
