#!/usr/bin/env python3
"""Publish all 12 VoodooCraft release JARs to Modrinth and CurseForge (pure stdlib)."""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from dataclasses import dataclass
from pathlib import Path

MODRINTH_API = "https://api.modrinth.com/v2"
MODRINTH_API_V3 = "https://api.modrinth.com/v3"
MODRINTH_ENVIRONMENT = "client_and_server"
CURSEFORGE_API = "https://minecraft.curseforge.com/api"
FABRIC_API_MODRINTH_ID = "P7dR8mSH"
FABRIC_API_CURSEFORGE_SLUG = "fabric-api"
REPO_URL = "https://github.com/Textic/VoodooCraft"

JAR_NAME_RE = re.compile(
    r"^voodoocraft-(?P<version>.+)\+(?P<mc>[^-]+)-(?P<loader>fabric|neoforge)\.jar$"
)

VERSION_METADATA: dict[str, tuple[list[str], str]] = {
    "1.21.1": (["1.21.1"], "Java 21"),
    "1.21.11": (["1.21.11"], "Java 21"),
    "26.1.2": (["26.1", "26.1.1", "26.1.2"], "Java 25"),
    "26.2": (["26.2"], "Java 25"),
    "26.3": (["26.3"], "Java 25"),
    "26.4": (["26.4"], "Java 25"),
}

CANONICAL_ORDER: list[tuple[str, str]] = [
    ("1.21.1", "fabric"),
    ("1.21.1", "neoforge"),
    ("1.21.11", "fabric"),
    ("1.21.11", "neoforge"),
    ("26.1.2", "fabric"),
    ("26.1.2", "neoforge"),
    ("26.2", "fabric"),
    ("26.2", "neoforge"),
    ("26.3", "fabric"),
    ("26.3", "neoforge"),
    ("26.4", "fabric"),
    ("26.4", "neoforge"),
]


@dataclass(frozen=True)
class JarArtifact:
    path: Path
    version: str
    mc_version: str
    loader: str
    mc_tags: list[str]
    java_tag: str

    @property
    def loader_display(self) -> str:
        return "Fabric" if self.loader == "fabric" else "NeoForge"

    @property
    def version_number(self) -> str:
        return f"{self.version}+{self.mc_version}-{self.loader}"

    @property
    def display_name(self) -> str:
        return f"VoodooCraft {self.version} ({self.mc_version} {self.loader_display})"


def read_gradle_version(repo_root: Path) -> str | None:
    props_path = repo_root / "gradle.properties"
    if not props_path.is_file():
        return None
    for raw_line in props_path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if line.startswith("mod.version="):
            return line.split("=", 1)[1].strip()
    return None


def discover_jars(jars_dir: Path, expected_version: str | None) -> list[JarArtifact]:
    if not jars_dir.is_dir():
        raise FileNotFoundError(f"JAR directory does not exist: {jars_dir}")

    found: dict[tuple[str, str], JarArtifact] = {}
    for jar_path in sorted(jars_dir.glob("*.jar")):
        match = JAR_NAME_RE.match(jar_path.name)
        if not match:
            continue
        ver = match.group("version")
        mc = match.group("mc")
        loader = match.group("loader")
        if expected_version and ver != expected_version:
            continue
        if mc not in VERSION_METADATA:
            raise ValueError(f"Unsupported Minecraft version {mc!r} in {jar_path.name}")
        mc_tags, java_tag = VERSION_METADATA[mc]
        found[(mc, loader)] = JarArtifact(
            path=jar_path,
            version=ver,
            mc_version=mc,
            loader=loader,
            mc_tags=list(mc_tags),
            java_tag=java_tag,
        )

    ordered: list[JarArtifact] = []
    missing: list[str] = []
    for key in CANONICAL_ORDER:
        if key in found:
            ordered.append(found[key])
        else:
            missing.append(f"{key[0]}-{key[1]}")

    if missing:
        raise FileNotFoundError(
            f"Missing {len(missing)}/12 expected JAR(s) in {jars_dir}: {', '.join(missing)}"
        )
    return ordered


def encode_multipart(
    fields: dict[str, tuple[str, str]],
    file_field: str,
    file_path: Path,
    file_content_type: str = "application/java-archive",
) -> tuple[bytes, str]:
    boundary = f"----VoodooCraftBoundary{uuid.uuid4().hex}"
    chunks: list[bytes] = []

    for name, (value, content_type) in fields.items():
        chunks.append(f"--{boundary}\r\n".encode("utf-8"))
        chunks.append(f'Content-Disposition: form-data; name="{name}"\r\n'.encode("utf-8"))
        if content_type:
            chunks.append(f"Content-Type: {content_type}\r\n".encode("utf-8"))
        chunks.append(b"\r\n")
        chunks.append(value.encode("utf-8"))
        chunks.append(b"\r\n")

    chunks.append(f"--{boundary}\r\n".encode("utf-8"))
    chunks.append(
        f'Content-Disposition: form-data; name="{file_field}"; filename="{file_path.name}"\r\n'.encode(
            "utf-8"
        )
    )
    chunks.append(f"Content-Type: {file_content_type}\r\n\r\n".encode("utf-8"))
    chunks.append(file_path.read_bytes())
    chunks.append(b"\r\n")
    chunks.append(f"--{boundary}--\r\n".encode("utf-8"))

    return b"".join(chunks), f"multipart/form-data; boundary={boundary}"


def http_json(
    url: str,
    headers: dict[str, str],
    method: str = "GET",
    body: bytes | None = None,
) -> object:
    req = urllib.request.Request(url, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            raw = resp.read().decode("utf-8")
            return json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        err_body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code} {method} {url}: {err_body}") from exc


def build_modrinth_payload(
    artifact: JarArtifact,
    project_id: str,
    changelog: str,
    game_versions: list[str],
) -> dict[str, object]:
    dependencies: list[dict[str, str]] = []
    if artifact.loader == "fabric":
        dependencies.append(
            {
                "project_id": FABRIC_API_MODRINTH_ID,
                "dependency_type": "required",
            }
        )

    return {
        "name": artifact.display_name,
        "version_number": artifact.version_number,
        "changelog": changelog,
        "dependencies": dependencies,
        "game_versions": game_versions,
        "version_type": "release",
        "loaders": [artifact.loader],
        "featured": True,
        "project_id": project_id,
        "file_parts": ["file"],
        "primary_file": "file",
    }


def publish_modrinth(
    artifacts: list[JarArtifact],
    changelog: str,
    user_agent: str,
    dry_run: bool,
) -> int:
    token = os.environ.get("MODRINTH_TOKEN", "").strip()
    project_id = os.environ.get("MODRINTH_PROJECT_ID", "").strip()

    if not dry_run and (not token or not project_id):
        print("[Modrinth] Skipping: MODRINTH_TOKEN and/or MODRINTH_PROJECT_ID not configured.")
        return 0

    effective_project = project_id or "<MODRINTH_PROJECT_ID>"
    if dry_run:
        print(f"[Modrinth] Dry-run plan for project {effective_project} ({len(artifacts)} JARs):")
        for art in artifacts:
            payload = build_modrinth_payload(art, effective_project, changelog, art.mc_tags)
            print(
                f"  - {art.path.name} -> version_number={payload['version_number']}, "
                f"loaders={payload['loaders']}, game_versions={payload['game_versions']}, "
                f"deps={len(payload['dependencies'])}, environment={MODRINTH_ENVIRONMENT}"
            )
        return 0

    headers = {
        "User-Agent": user_agent,
        "Authorization": token,
    }

    print(f"[Modrinth] Fetching valid game_version tags and existing versions for {project_id}...")
    tag_list = http_json(f"{MODRINTH_API}/tag/game_version", headers=headers)
    valid_versions = {
        str(entry["version"])
        for entry in tag_list
        if isinstance(entry, dict) and "version" in entry
    }

    existing_list = http_json(f"{MODRINTH_API}/project/{project_id}/version", headers=headers)
    existing_numbers = {
        str(entry["version_number"])
        for entry in existing_list
        if isinstance(entry, dict) and "version_number" in entry
    }

    uploaded = 0
    skipped = 0
    for art in artifacts:
        if art.version_number in existing_numbers:
            print(f"  [SKIP] {art.version_number} already exists on Modrinth.")
            skipped += 1
            continue

        matched_versions = [v for v in art.mc_tags if v in valid_versions]
        if not matched_versions:
            print(
                f"  [WARN] Skipping {art.path.name}: none of {art.mc_tags} are registered on Modrinth yet."
            )
            skipped += 1
            continue

        payload = build_modrinth_payload(art, project_id, changelog, matched_versions)
        body, content_type = encode_multipart(
            fields={"data": (json.dumps(payload), "application/json; charset=utf-8")},
            file_field="file",
            file_path=art.path,
        )
        post_headers = dict(headers)
        post_headers["Content-Type"] = content_type

        resp = http_json(f"{MODRINTH_API}/version", headers=post_headers, method="POST", body=body)
        ver_id = resp.get("id", "unknown") if isinstance(resp, dict) else "unknown"
        if ver_id != "unknown":
            patch_headers = dict(headers)
            patch_headers["Content-Type"] = "application/json"
            patch_body = json.dumps({"environment": MODRINTH_ENVIRONMENT}).encode("utf-8")
            http_json(
                f"{MODRINTH_API_V3}/version/{ver_id}",
                headers=patch_headers,
                method="PATCH",
                body=patch_body,
            )
        print(
            f"  [OK] Uploaded {art.path.name} -> Modrinth version id={ver_id} "
            f"(game_versions={matched_versions}, environment={MODRINTH_ENVIRONMENT})"
        )
        uploaded += 1

    print(f"[Modrinth] Complete: {uploaded} uploaded, {skipped} skipped.")
    return 0


def build_curseforge_payload(
    artifact: JarArtifact,
    changelog: str,
    game_version_ids: list[int],
) -> dict[str, object]:
    payload: dict[str, object] = {
        "changelog": changelog,
        "changelogType": "markdown",
        "displayName": artifact.display_name,
        "gameVersions": sorted(set(game_version_ids)),
        "releaseType": "release",
    }
    if artifact.loader == "fabric":
        payload["relations"] = {
            "projects": [
                {
                    "slug": FABRIC_API_CURSEFORGE_SLUG,
                    "type": "requiredDependency",
                }
            ]
        }
    return payload


def resolve_curseforge_version_maps(
    headers: dict[str, str],
) -> tuple[dict[str, int], dict[str, int], dict[str, int], list[int]]:
    raw_types = http_json(f"{CURSEFORGE_API}/game/version-types", headers=headers)
    raw_versions = http_json(f"{CURSEFORGE_API}/game/versions", headers=headers)

    mc_type_ids: set[int] = set()
    loader_type_ids: set[int] = set()
    java_type_ids: set[int] = set()
    env_type_ids: set[int] = set()

    for vt in raw_types:
        if not isinstance(vt, dict):
            continue
        vt_id = int(vt["id"])
        slug = str(vt.get("slug", "")).lower()
        name = str(vt.get("name", "")).lower()
        if slug.startswith("minecraft-") or name.startswith("minecraft "):
            mc_type_ids.add(vt_id)
        elif slug == "modloader" or "modloader" in slug or "modloader" in name:
            loader_type_ids.add(vt_id)
        elif slug == "java" or name == "java":
            java_type_ids.add(vt_id)
        elif slug == "environment" or name == "environment":
            env_type_ids.add(vt_id)

    mc_map: dict[str, int] = {}
    loader_map: dict[str, int] = {}
    java_map: dict[str, int] = {}
    env_ids: list[int] = []

    for ver in raw_versions:
        if not isinstance(ver, dict):
            continue
        vid = int(ver["id"])
        vt_id = int(ver.get("gameVersionTypeID", -1))
        name = str(ver.get("name", ""))
        if vt_id in mc_type_ids:
            mc_map[name] = vid
        elif vt_id in loader_type_ids:
            loader_map[name.lower()] = vid
        elif vt_id in java_type_ids:
            java_map[name.lower()] = vid
        elif vt_id in env_type_ids and name.lower() in {"client", "server"}:
            env_ids.append(vid)

    return mc_map, loader_map, java_map, sorted(set(env_ids))


def publish_curseforge(
    artifacts: list[JarArtifact],
    changelog: str,
    user_agent: str,
    dry_run: bool,
) -> int:
    token = os.environ.get("CURSEFORGE_TOKEN", "").strip()
    project_id = os.environ.get("CURSEFORGE_PROJECT_ID", "").strip()

    if not dry_run and (not token or not project_id):
        print("[CurseForge] Skipping: CURSEFORGE_TOKEN and/or CURSEFORGE_PROJECT_ID not configured.")
        return 0

    effective_project = project_id or "<CURSEFORGE_PROJECT_ID>"
    if dry_run:
        print(f"[CurseForge] Dry-run plan for project {effective_project} ({len(artifacts)} JARs):")
        for art in artifacts:
            payload = build_curseforge_payload(art, changelog, [])
            rel_count = (
                len(payload.get("relations", {}).get("projects", []))
                if isinstance(payload.get("relations"), dict)
                else 0
            )
            print(
                f"  - {art.path.name} -> displayName={payload['displayName']!r}, "
                f"mc_tags={art.mc_tags}, loader={art.loader_display}, "
                f"java={art.java_tag}, relations={rel_count}"
            )
        return 0

    headers = {
        "User-Agent": user_agent,
        "X-Api-Token": token,
    }

    print(f"[CurseForge] Fetching game version types and IDs for project {project_id}...")
    mc_map, loader_map, java_map, env_ids = resolve_curseforge_version_maps(headers)

    uploaded = 0
    skipped = 0
    for art in artifacts:
        mc_ids = [mc_map[tag] for tag in art.mc_tags if tag in mc_map]
        if not mc_ids:
            print(
                f"  [WARN] Skipping {art.path.name}: none of {art.mc_tags} are registered on CurseForge yet."
            )
            skipped += 1
            continue

        game_version_ids = list(mc_ids)
        loader_id = loader_map.get(art.loader.lower())
        if loader_id is not None:
            game_version_ids.append(loader_id)
        java_id = java_map.get(art.java_tag.lower())
        if java_id is not None:
            game_version_ids.append(java_id)
        game_version_ids.extend(env_ids)

        payload = build_curseforge_payload(art, changelog, game_version_ids)
        body, content_type = encode_multipart(
            fields={"metadata": (json.dumps(payload), "application/json; charset=utf-8")},
            file_field="file",
            file_path=art.path,
        )
        post_headers = dict(headers)
        post_headers["Content-Type"] = content_type

        resp = http_json(
            f"{CURSEFORGE_API}/projects/{project_id}/upload-file",
            headers=post_headers,
            method="POST",
            body=body,
        )
        file_id = resp.get("id", "unknown") if isinstance(resp, dict) else "unknown"
        print(
            f"  [OK] Uploaded {art.path.name} -> CurseForge file id={file_id} "
            f"(gameVersions={payload['gameVersions']})"
        )
        uploaded += 1

    print(f"[CurseForge] Complete: {uploaded} uploaded, {skipped} skipped.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Upload all 12 VoodooCraft release JARs to Modrinth and CurseForge."
    )
    parser.add_argument(
        "--jars-dir",
        type=Path,
        default=Path("build/libs/all"),
        help="Directory containing the 12 built VoodooCraft JAR files.",
    )
    parser.add_argument(
        "--version",
        type=str,
        default=None,
        help="Expected mod version (defaults to mod.version in gradle.properties).",
    )
    parser.add_argument(
        "--changelog-file",
        type=Path,
        default=None,
        help="Path to Markdown changelog file for release notes.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Validate JAR discovery and print Modrinth/CurseForge upload plans without posting.",
    )
    args = parser.parse_args()

    repo_root = Path(__file__).resolve().parent.parent
    version = args.version or read_gradle_version(repo_root)

    try:
        artifacts = discover_jars(args.jars_dir, version)
    except (FileNotFoundError, ValueError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    resolved_version = version or artifacts[0].version
    if args.changelog_file and args.changelog_file.is_file():
        changelog = args.changelog_file.read_text(encoding="utf-8").strip()
    else:
        changelog = f"VoodooCraft v{resolved_version} release ({REPO_URL}/releases)"

    user_agent = f"Textic/VoodooCraft/{resolved_version} ({REPO_URL})"

    print(f"Prepared {len(artifacts)} VoodooCraft {resolved_version} JARs from {args.jars_dir}.")

    rc = 0
    try:
        rc |= publish_modrinth(artifacts, changelog, user_agent, args.dry_run)
    except Exception as exc:
        print(f"[Modrinth] ERROR: {exc}", file=sys.stderr)
        rc = 1

    try:
        rc |= publish_curseforge(artifacts, changelog, user_agent, args.dry_run)
    except Exception as exc:
        print(f"[CurseForge] ERROR: {exc}", file=sys.stderr)
        rc = 1

    return rc


if __name__ == "__main__":
    raise SystemExit(main())
