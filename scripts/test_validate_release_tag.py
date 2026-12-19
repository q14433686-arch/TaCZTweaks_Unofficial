#!/usr/bin/env python3
"""Regression tests for Fabric release-tag normalization."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))

from validate_release_tag import (
    expected_release_tag,
    read_minecraft_version,
    read_mod_version,
    validate_release_tag,
)


def test_hotfix_one_matches_the_published_tag_convention() -> None:
    mc = read_minecraft_version()
    version = f"2.14.2+fabric.{mc}.Beta-1-hotfix1"
    tag = f"{mc}_BETA_1_HOTFIX-1"
    assert expected_release_tag(version) == tag
    assert validate_release_tag(tag, version) == tag


def test_current_version_maps_to_the_current_tag() -> None:
    # Derived from gradle.properties instead of a literal so a version bump cannot leave
    # this assertion pinning the previous release (same trap as the version-gate test).
    mc = read_minecraft_version()
    version = read_mod_version()
    suffix = version.split(f"+fabric.{mc}.", 1)[1]
    expected_suffix = suffix.upper().replace(".", "_").replace("-", "_")
    expected_suffix = re.sub(r"_HOTFIX(\d+)$", r"_HOTFIX-\1", expected_suffix)
    assert expected_release_tag(version) == f"{mc}_{expected_suffix}"


def test_hotfix_sequence_keeps_the_hyphen_for_multiple_digits() -> None:
    mc = read_minecraft_version()
    assert (
        expected_release_tag(f"2.14.2+fabric.{mc}.Beta-1-hotfix12")
        == f"{mc}_BETA_1_HOTFIX-12"
    )


def test_non_current_minecraft_version_is_rejected() -> None:
    mc = read_minecraft_version()
    other = "26.2" if mc != "26.2" else "26.1.2"
    try:
        expected_release_tag(f"2.14.2+fabric.{other}.Beta-1-hotfix1")
    except ValueError:
        pass
    else:
        raise AssertionError(f"release tags must only be generated for the {mc} line")


def test_incorrect_tag_is_rejected() -> None:
    mc = read_minecraft_version()
    try:
        validate_release_tag(
            f"{mc}_BETA_1_HOTFIX2", f"2.14.2+fabric.{mc}.Beta-1-hotfix2"
        )
    except ValueError:
        pass
    else:
        raise AssertionError("the unhyphenated HOTFIX2 spelling must not be accepted")