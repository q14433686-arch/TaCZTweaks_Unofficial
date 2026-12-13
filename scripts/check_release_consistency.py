#!/usr/bin/env python3
"""Cross-file release consistency checks for TaCZ Tweaks (Refabricated)."""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

# Mirrors scripts/download_dependencies.py: a manifest row whose SHA-256 is not pinned yet.
PENDING_SHA = "UNVERIFIED_PENDING_CI"


def read_properties(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def fail(message: str) -> None:
    raise SystemExit(message)


def check_manifest(require_deps: bool) -> None:
    manifest = ROOT / "RESOURCE_IMPORT_MANIFEST.tsv"
    with manifest.open("r", encoding="utf-8", newline="") as handle:
        reader = csv.DictReader(handle, delimiter="\t")
        required = {
            "path", "source_url", "upstream_project", "upstream_version", "sha256",
            "license", "use", "bundled_in_release_jar",
        }
        missing = required.difference(reader.fieldnames or [])
        if missing:
            fail(f"{manifest.name} missing columns: {sorted(missing)}")
        for row in reader:
            if not row.get("path"):
                continue
            path = ROOT / row["path"]
            expected = row["sha256"].strip()
            if not path.is_file():
                # libs/*.jar are not committed (see .gitignore); they are rebuilt from this
                # manifest by scripts/download_dependencies.py. Only the jobs that actually
                # restored them (build.yml) demand their presence.
                if require_deps:
                    fail(f"Manifest file is missing: {row['path']}")
                print(f"SKIP (not restored) {row['path']}")
                continue
            actual = sha256(path)
            if expected == PENDING_SHA:
                print(f"PENDING {row['path']} sha256={actual} (pin this in the manifest)")
                continue
            if actual != expected:
                fail(f"Checksum mismatch for {row['path']}: expected {expected}, got {actual}")
            for column in required - {"path", "sha256"}:
                if not row.get(column):
                    fail(f"Manifest row for {row['path']} has empty {column}")


def _semver_key(value: str) -> tuple[int, ...]:
    """Numeric ordering key for a Fabric/SemVer version string.

    Only the numeric release part is compared: "1.14.1+kotlin.2.4.20" -> (1, 14, 1).
    Build metadata after '+' is ignored, which is what Fabric's own comparison does.
    """
    core = value.split("+", 1)[0].split("-", 1)[0]
    parts = []
    for chunk in core.split("."):
        parts.append(int(chunk) if chunk.isdigit() else 0)
    return tuple(parts)


def _satisfies(version: str, predicate: str) -> bool:
    """Evaluate one space-separated Fabric dependency range against a concrete version.

    Supports the operators this project actually uses: '=', '>=', '>', '<=', '<' and '*'.
    """
    predicate = predicate.strip()
    if not predicate or predicate == "*":
        return True
    for op in (">=", "<=", "=", ">", "<"):
        if predicate.startswith(op):
            bound = predicate[len(op):].strip()
            actual, expected = _semver_key(version), _semver_key(bound)
            if op == "=":
                # '=1.2.3' must match exactly, including build metadata.
                return version == bound
            if op == ">=":
                return actual >= expected
            if op == "<=":
                return actual <= expected
            if op == ">":
                return actual > expected
            return actual < expected
    # A bare version behaves like '='.
    return version == predicate


def read_yacl_manifest_version() -> str:
    """Read the exact YACL artifact version used by the Gradle build."""
    manifest_path = ROOT / "RESOURCE_IMPORT_MANIFEST.tsv"
    with manifest_path.open(encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle, delimiter="\t"))
    matches = [row for row in rows if row.get("path") == "libs/yacl-fabric.jar"]
    if len(matches) != 1 or not matches[0].get("upstream_version"):
        fail(
            "RESOURCE_IMPORT_MANIFEST.tsv must contain exactly one "
            "libs/yacl-fabric.jar row with upstream_version"
        )
    return matches[0]["upstream_version"].strip()


def check_declared_ranges_include_built_versions(props: dict[str, str], meta: dict) -> None:
    """Every version we compile against must satisfy the range we ship to users.

    The check covers Gradle properties for Loader, Fabric API and FLK, plus the exact
    YACL version recorded for the local compile jar in RESOURCE_IMPORT_MANIFEST.tsv.
    This guards against metadata that looks plausible but excludes the dependency the
    build itself requires, which would make Fabric reject the mod at startup.
    """
    depends = meta.get("depends", {})
    # Source of compile version -> fabric.mod.json depends key.
    built_versions = {
        "loader_version": (props.get("loader_version"), "fabricloader"),
        "fabric_version": (props.get("fabric_version"), "fabric-api"),
        "flk_version": (props.get("flk_version"), "fabric-language-kotlin"),
        "RESOURCE_IMPORT_MANIFEST.tsv YACL upstream_version": (
            read_yacl_manifest_version(),
            "yet_another_config_lib_v3",
        ),
    }
    for source, (built, depend_key) in built_versions.items():
        declared = depends.get(depend_key)
        if not built or not declared:
            fail(f"missing compile or declared dependency version for {source} / {depend_key}")
        # A range is space-separated predicates that must ALL hold.
        if not all(_satisfies(built, part) for part in str(declared).split()):
            fail(
                f"fabric.mod.json depends.{depend_key} = '{declared}' excludes the version "
                f"this build actually uses ({source} = {built}). Users would get "
                f"'Incompatible mods found'."
            )


def check_fabric_loader_range_is_lower_bound_only(props: dict[str, str], meta: dict) -> None:
    """Keep the Loader dependency open-ended above the minimum used to compile."""
    declared = meta.get("depends", {}).get("fabricloader", "")
    expected = f">={props['loader_version']}"
    if declared != expected:
        fail(
            f"fabric.mod.json depends.fabricloader should be the lower-bound-only range "
            f"'{expected}' (no upper cap); got '{declared}'."
        )


def check_fabric_api_range_is_lower_bound_only(props: dict[str, str], meta: dict) -> None:
    """Keep Fabric API open-ended above its tested minimum.

    Fabric API releases for one Minecraft line can advance without changing the
    supported game version. An arbitrary upper bound rejects such updates even though
    this mod's Minecraft dependency is pinned separately. Keep the selected build
    version as the minimum, with no cap.
    """
    declared = meta.get("depends", {}).get("fabric-api", "")
    expected = f">={props['fabric_version']}"
    if declared != expected:
        fail(
            f"fabric.mod.json depends.fabric-api should be the lower-bound-only range "
            f"'{expected}' (no upper cap); got '{declared}'. An upper cap can reject "
            f"newer Fabric API releases for the same Minecraft line."
        )


def check_flk_and_yacl_ranges_are_lower_bound_only(props: dict[str, str], meta: dict) -> None:
    """Keep FLK and YACL open-ended above the versions used to compile."""
    minimums = {
        "fabric-language-kotlin": props["flk_version"],
        "yet_another_config_lib_v3": read_yacl_manifest_version(),
    }
    for depend_key, minimum in minimums.items():
        declared = meta.get("depends", {}).get(depend_key, "")
        expected = f">={minimum}"
        if declared != expected:
            fail(
                f"fabric.mod.json depends.{depend_key} should be the lower-bound-only range "
                f"'{expected}' (no upper cap or exact pin); got '{declared}'."
            )


def check_metadata() -> tuple[dict[str, str], dict]:
    props = read_properties(ROOT / "gradle.properties")
    meta = json.loads((ROOT / "src/main/resources/fabric.mod.json").read_text(encoding="utf-8"))

    if meta["version"] != "${version}":
        fail("fabric.mod.json should keep ${version} placeholder for Gradle expansion")
    contact = meta.get("contact") or {}
    for key in ("homepage", "sources", "issues"):
        if "TaCZTweaks_Unofficial" not in contact.get(key, ""):
            fail(f"fabric.mod.json contact.{key} is missing repository URL")
    if not meta.get("contributors"):
        fail("fabric.mod.json contributors is empty")

    expected_depends = {
        "minecraft": f"={props['minecraft_version']}",
        "java": ">=25",
        "tacz": "=1.2.0+fabric.26.3.R1-hotfix2",
    }
    for key, value in expected_depends.items():
        if meta["depends"].get(key) != value:
            fail(f"fabric.mod.json depends.{key} expected {value}, got {meta['depends'].get(key)}")
    if meta.get("suggests", {}).get("modmenu") != "*":
        fail("fabric.mod.json should suggest modmenu: *")
    check_fabric_loader_range_is_lower_bound_only(props, meta)
    check_fabric_api_range_is_lower_bound_only(props, meta)
    check_flk_and_yacl_ranges_are_lower_bound_only(props, meta)
    check_declared_ranges_include_built_versions(props, meta)
    return props, meta


def check_runtime_version_gate(meta: dict) -> None:
    """The hardcoded runtime TaCZ gate must agree with the declared dependency.

    TaCZTweaks.java refuses to initialise unless the installed TaCZ matches
    SUPPORTED_TACZ_VERSION_PREFIX + a revision >= MIN_SUPPORTED_TACZ_REVISION. That check
    runs only inside the game, so a stale value survives compilation, the mixin audit and
    packaging untouched, and then hard-crashes every user at startup.

    That is exactly what happened on 2026-09-22: the 26.3 branch still gated on
    "1.1.8+fabric.26.2.R2" and threw

        TaCZ Tweaks requires TaCZ 1.1.8+fabric.26.2.R2 or a later R<n> build for
        Minecraft 26.2, found 1.1.8+fabric.26.3.R1

    So: parse the constants out of the Java source and require that the version we declare
    in fabric.mod.json would actually pass the gate.
    """
    source = (ROOT / "src/main/java/me/muksc/tacztweaks/TaCZTweaks.java").read_text(encoding="utf-8")

    def constant(name: str) -> str | None:
        match = re.search(rf'{name}\s*=\s*"([^"]+)"', source)
        return match.group(1) if match else None

    prefix = constant("SUPPORTED_TACZ_VERSION_PREFIX")
    supported = constant("SUPPORTED_TACZ_VERSION")
    if prefix is None or supported is None:
        fail("could not parse the TaCZ version gate constants from TaCZTweaks.java")

    revision_match = re.search(
        r"MIN_SUPPORTED_TACZ_REVISION\s*=\s*BigInteger\.(?:valueOf\((\d+)\)|(ONE)|(ZERO))", source
    )
    if not revision_match:
        fail("could not parse MIN_SUPPORTED_TACZ_REVISION from TaCZTweaks.java")
    if revision_match.group(1) is not None:
        minimum = int(revision_match.group(1))
    else:
        minimum = 1 if revision_match.group(2) else 0

    declared = meta.get("depends", {}).get("tacz", "")
    required = declared.lstrip("=").strip()
    if not required:
        fail("fabric.mod.json does not declare a tacz dependency")

    if not required.startswith(prefix):
        fail(
            f"runtime gate accepts only '{prefix}<n>' but fabric.mod.json requires "
            f"'{required}'. The mod would refuse to start against its own declared "
            f"dependency."
        )
    revision_text = required[len(prefix):].split("-", 1)[0]
    if not revision_text.isdigit():
        fail(f"cannot read the R-revision out of the declared tacz version '{required}'")
    if int(revision_text) < minimum:
        fail(
            f"runtime gate demands revision >= R{minimum} but fabric.mod.json requires "
            f"'{required}'. The mod would refuse to start against its own declared "
            f"dependency."
        )
    # The advertised constant should itself be the version we depend on.
    if supported != required:
        fail(
            f"TaCZTweaks.SUPPORTED_TACZ_VERSION ('{supported}') disagrees with the declared "
            f"tacz dependency ('{required}')"
        )


def check_docs(props: dict[str, str]) -> None:
    version = props["mod_version"]
    required_docs = [
        "CHANGELOG.md", "LICENSES.md", "THIRD_PARTY_NOTICES.md", "docs/CONFIGURATION.md",
        "docs/COMPATIBILITY.md", "docs/KNOWN_ISSUES.md", "docs/data/README.md",
        "docs/data/BULLET_INTERACTIONS.md", "docs/data/BULLET_SOUNDS.md",
        "docs/data/BULLET_PARTICLES.md", "docs/data/MELEE_INTERACTIONS.md",
        "docs/data/SELECTORS.md", "docs/data/MIGRATION.md",
    ]
    for rel in required_docs:
        if not (ROOT / rel).is_file():
            fail(f"Required release doc missing: {rel}")
    for rel in ("README.md", "CHANGELOG.md", "BUILD.md"):
        text = (ROOT / rel).read_text(encoding="utf-8")
        if version not in text:
            fail(f"{rel} does not mention current mod_version {version}")

    # Platform project-description copy is intentionally evergreen: it must not embed the
    # exact Minecraft/file version or release stage. File-specific versions belong to the upload
    # metadata and changelog, not the reusable Modrinth/CurseForge project text.
    for rel in ("docs/publish/Modrinth.md", "docs/publish/CurseForge.md"):
        text = (ROOT / rel).read_text(encoding="utf-8")
        for forbidden in (version, props["minecraft_version"], "Beta-1"):
            if forbidden in text:
                fail(f"{rel} should not embed reusable-publication forbidden token {forbidden}")


def check_jar(path: Path, props: dict[str, str]) -> None:
    if not path.exists():
        return
    with zipfile.ZipFile(path) as jar:
        names = set(jar.namelist())
        for entry in [
            "fabric.mod.json", "icon.png", "tacztweaks.mixins.json",
            "META-INF/LICENSE_tacztweaks", "META-INF/THIRD_PARTY_NOTICES_tacztweaks.md",
        ]:
            if entry not in names:
                fail(f"{path} missing {entry}")
        meta = json.loads(jar.read("fabric.mod.json").decode("utf-8"))
        if meta["version"] != props["mod_version"]:
            fail(f"Jar version is {meta['version']}, expected {props['mod_version']}")
        forbidden = [n for n in names if n.endswith(".log") or n.startswith("fixtures/") or n.startswith("libs/")]
        if forbidden:
            fail(f"Jar contains forbidden entries: {forbidden}")


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--jar", type=Path, help="optional release jar to inspect")
    parser.add_argument(
        "--require-deps",
        action="store_true",
        help="fail when a manifest dependency is absent (use after download_dependencies.py)",
    )
    args = parser.parse_args(argv)

    check_manifest(require_deps=args.require_deps)
    props, meta = check_metadata()
    check_runtime_version_gate(meta)
    check_docs(props)
    if args.jar:
        check_jar(args.jar, props)
    print("RELEASE CONSISTENCY: OK")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
