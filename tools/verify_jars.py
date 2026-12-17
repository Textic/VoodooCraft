#!/usr/bin/env python3
"""Verify all 12 VoodooCraft release JARs produced by `./gradlew chiseledBuild`."""

from __future__ import annotations

import json
import re
import struct
import sys
import zipfile
from pathlib import Path

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"
PLACEHOLDER_RE = re.compile(r"\$\{[^}]+\}")

TARGETS: list[tuple[str, str, int]] = [
    ("1.21.1", "fabric", 65),
    ("1.21.1", "neoforge", 65),
    ("1.21.11", "fabric", 65),
    ("1.21.11", "neoforge", 65),
    ("26.1.2", "fabric", 69),
    ("26.1.2", "neoforge", 69),
    ("26.2", "fabric", 69),
    ("26.2", "neoforge", 69),
    ("26.3", "fabric", 69),
    ("26.3", "neoforge", 69),
    ("26.4", "fabric", 69),
    ("26.4", "neoforge", 69),
]

EXPECTED_MIXINS = {
    "BedSleepMixin",
    "ItemEntityMixin",
    "LivingEntityDeathMixin",
    "PlayerDropMixin",
    "PlayerInteractMixin",
    "PlayerJoinMixin",
    "ServerTickMixin",
    "SplashPotionMixin",
}

EXPECTED_CLIENT_MIXINS = {
    "client.MinecraftClientTickMixin",
}

EXPECTED_ITEM_PNGS = {
    "assets/voodoocraft/textures/item/abyssal_voodoo_doll.png",
    "assets/voodoocraft/textures/item/abyssal_voodoo_doll_bound.png",
    "assets/voodoocraft/textures/item/raw_abyssal_effigy.png",
    "assets/voodoocraft/textures/item/raw_soul_effigy.png",
    "assets/voodoocraft/textures/item/raw_straw_effigy.png",
    "assets/voodoocraft/textures/item/soul_voodoo_doll.png",
    "assets/voodoocraft/textures/item/soul_voodoo_doll_bound.png",
    "assets/voodoocraft/textures/item/straw_voodoo_doll.png",
    "assets/voodoocraft/textures/item/straw_voodoo_doll_bound.png",
    "assets/voodoocraft/textures/item/taglock_needle.png",
    "assets/voodoocraft/textures/item/taglock_needle_filled.png",
    "assets/voodoocraft/textures/item/voodoo_grimoire.png",
    "assets/voodoocraft/textures/item/voodoo_pin.png",
    "assets/voodoocraft/textures/item/voodoo_ward.png",
}

EXPECTED_BLOCK_PNGS = {
    "assets/voodoocraft/textures/block/voodoo_altar_bottom.png",
    "assets/voodoocraft/textures/block/voodoo_altar_cloth.png",
    "assets/voodoocraft/textures/block/voodoo_altar_side.png",
    "assets/voodoocraft/textures/block/voodoo_altar_top.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier1_cloth.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier1_side.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier1_top.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier2_cloth.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier2_side.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier2_top.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier3_cloth.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier3_side.png",
    "assets/voodoocraft/textures/block/voodoo_altar_tier3_top.png",
    "assets/voodoocraft/textures/block/ward_table_bottom.png",
    "assets/voodoocraft/textures/block/ward_table_side.png",
    "assets/voodoocraft/textures/block/ward_table_top.png",
}

EXPECTED_RECIPES = {
    "data/voodoocraft/recipe/raw_abyssal_effigy.json",
    "data/voodoocraft/recipe/raw_soul_effigy.json",
    "data/voodoocraft/recipe/raw_straw_effigy.json",
    "data/voodoocraft/recipe/taglock_needle.json",
    "data/voodoocraft/recipe/voodoo_altar.json",
    "data/voodoocraft/recipe/voodoo_grimoire.json",
    "data/voodoocraft/recipe/voodoo_pin.json",
    "data/voodoocraft/recipe/voodoo_ward.json",
    "data/voodoocraft/recipe/ward_table.json",
}

EXPECTED_WARD_TABLE_JSONS = {
    "data/voodoocraft/loot_table/blocks/ward_table.json",
    "assets/voodoocraft/blockstates/ward_table.json",
    "assets/voodoocraft/models/block/ward_table.json",
    "assets/voodoocraft/models/item/ward_table.json",
}

EXPECTED_ADVANCEMENTS = {
    "data/voodoocraft/advancement/abyssal_doll.json",
    "data/voodoocraft/advancement/bind_doll.json",
    "data/voodoocraft/advancement/cleanse_doll.json",
    "data/voodoocraft/advancement/first_curse.json",
    "data/voodoocraft/advancement/first_doll.json",
    "data/voodoocraft/advancement/first_taglock.json",
    "data/voodoocraft/advancement/root.json",
    "data/voodoocraft/advancement/void_return.json",
    "data/voodoocraft/advancement/ward_protection.json",
}


def read_gradle_properties(path: Path) -> dict[str, str]:
    props: dict[str, str] = {}
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        props[key.strip()] = value.strip()
    return props


def check_png_rgba(data: bytes, expected_size: int) -> str | None:
    if len(data) < 26 or not data.startswith(PNG_SIGNATURE):
        return "invalid PNG signature"
    if data[12:16] != b"IHDR":
        return "missing IHDR chunk"
    width, height, bit_depth, color_type = struct.unpack(">IIBB", data[16:26])
    if width != expected_size or height != expected_size:
        return f"expected {expected_size}x{expected_size}, got {width}x{height}"
    if bit_depth != 8 or color_type != 6:
        return f"expected 8-bit RGBA (bd=8, ct=6), got bd={bit_depth}, ct={color_type}"
    return None


def verify_jar(jar_path: Path, mc_version: str, loader: str, expected_major: int) -> list[str]:
    errors: list[str] = []
    expected_java = expected_major - 44

    if not jar_path.is_file():
        return [f"missing JAR: {jar_path}"]
    if jar_path.stat().st_size == 0:
        return [f"empty JAR: {jar_path}"]

    with zipfile.ZipFile(jar_path, "r") as zf:
        names = zf.namelist()
        name_set = set(names)

        # 1. Zero duplicate zip entries
        if len(names) != len(name_set):
            seen: set[str] = set()
            dups: set[str] = set()
            for entry in names:
                if entry in seen:
                    dups.add(entry)
                seen.add(entry)
            errors.append(f"duplicate zip entries: {sorted(dups)}")

        # 2. Bytecode major version check on all mod classes
        mod_classes = [n for n in name_set if n.startswith("com/voodoocraft/") and n.endswith(".class")]
        if not mod_classes:
            errors.append("no compiled classes found under com/voodoocraft/")
        for cls in sorted(mod_classes):
            raw = zf.read(cls)
            if len(raw) < 8 or raw[:4] != b"\xca\xfe\xba\xbe":
                errors.append(f"{cls}: invalid Java class header")
                continue
            _, major = struct.unpack(">HH", raw[4:8])
            if major != expected_major:
                errors.append(f"{cls}: expected bytecode major {expected_major} (Java {expected_java}), got {major}")

        # 3. Exclusive loader metadata & cross-loader class isolation
        has_fabric_meta = "fabric.mod.json" in name_set
        has_neoforge_meta = "META-INF/neoforge.mods.toml" in name_set
        if loader == "fabric":
            if not has_fabric_meta:
                errors.append("missing fabric.mod.json")
            if has_neoforge_meta:
                errors.append("unexpected META-INF/neoforge.mods.toml in Fabric JAR")
            if any(c.startswith("com/voodoocraft/neoforge/") for c in mod_classes):
                errors.append("unexpected NeoForge classes in Fabric JAR")
            if has_fabric_meta:
                meta_text = zf.read("fabric.mod.json").decode("utf-8")
                if PLACEHOLDER_RE.search(meta_text):
                    errors.append("unexpanded placeholder in fabric.mod.json")
                try:
                    fmj = json.loads(meta_text)
                    authors = fmj.get("authors", [])
                    if "Textic" not in authors:
                        errors.append(f"fabric.mod.json authors missing 'Textic': {authors!r}")
                    if fmj.get("license") != "MIT":
                        errors.append(f"fabric.mod.json license={fmj.get('license')!r}, expected 'MIT'")
                    if fmj.get("icon") != "assets/voodoocraft/icon.png":
                        errors.append(f"fabric.mod.json icon={fmj.get('icon')!r}, expected 'assets/voodoocraft/icon.png'")
                    contact = fmj.get("contact", {})
                    for key in ("homepage", "sources", "issues"):
                        if not contact.get(key):
                            errors.append(f"fabric.mod.json missing contact.{key}")
                except json.JSONDecodeError as exc:
                    errors.append(f"invalid JSON in fabric.mod.json: {exc}")
        elif loader == "neoforge":
            if not has_neoforge_meta:
                errors.append("missing META-INF/neoforge.mods.toml")
            if has_fabric_meta:
                errors.append("unexpected fabric.mod.json in NeoForge JAR")
            if any(c.startswith("com/voodoocraft/fabric/") for c in mod_classes):
                errors.append("unexpected Fabric classes in NeoForge JAR")
            if has_neoforge_meta:
                toml_text = zf.read("META-INF/neoforge.mods.toml").decode("utf-8")
                if PLACEHOLDER_RE.search(toml_text):
                    errors.append("unexpanded placeholder in META-INF/neoforge.mods.toml")
                if 'config = "voodoocraft.mixins.json"' not in toml_text:
                    errors.append("voodoocraft.mixins.json not registered in META-INF/neoforge.mods.toml")
                if 'authors = "Textic"' not in toml_text:
                    errors.append("authors = \"Textic\" missing in META-INF/neoforge.mods.toml")
                if 'license = "MIT"' not in toml_text:
                    errors.append("license = \"MIT\" missing in META-INF/neoforge.mods.toml")
                if 'logoFile = "assets/voodoocraft/icon.png"' not in toml_text:
                    errors.append("logoFile missing in META-INF/neoforge.mods.toml")
                if 'issueTrackerURL = "https://github.com/Textic/VoodooCraft/issues"' not in toml_text:
                    errors.append("issueTrackerURL missing in META-INF/neoforge.mods.toml")
                if 'displayURL = "https://github.com/Textic/VoodooCraft"' not in toml_text:
                    errors.append("displayURL missing in META-INF/neoforge.mods.toml")

        # 3b. Official 512x512 RGBA mod icon & embedded LICENSE file
        icon_path = "assets/voodoocraft/icon.png"
        if icon_path not in name_set:
            errors.append(f"missing official mod icon: {icon_path}")
        else:
            icon_issue = check_png_rgba(zf.read(icon_path), 512)
            if icon_issue:
                errors.append(f"{icon_path}: {icon_issue}")

        license_entry = "LICENSE_voodoocraft" if "LICENSE_voodoocraft" in name_set else ("LICENSE" if "LICENSE" in name_set else None)
        if license_entry is None:
            errors.append("missing LICENSE (or LICENSE_voodoocraft) in JAR root")
        elif len(zf.read(license_entry).strip()) == 0:
            errors.append(f"empty license file in JAR: {license_entry}")

        # 4. Mixin config & all compiled Mixin classes (8 common + 1 client)
        if "voodoocraft.mixins.json" not in name_set:
            errors.append("missing voodoocraft.mixins.json")
        else:
            mixin_text = zf.read("voodoocraft.mixins.json").decode("utf-8")
            if PLACEHOLDER_RE.search(mixin_text):
                errors.append("unexpanded placeholder in voodoocraft.mixins.json")
            try:
                mixin_cfg = json.loads(mixin_text)
                expected_compat = f"JAVA_{expected_java}"
                if mixin_cfg.get("compatibilityLevel") != expected_compat:
                    errors.append(
                        f"voodoocraft.mixins.json compatibilityLevel={mixin_cfg.get('compatibilityLevel')}, expected {expected_compat}"
                    )
                listed = set(mixin_cfg.get("mixins", []))
                missing_listed = EXPECTED_MIXINS - listed
                if missing_listed:
                    errors.append(f"mixins missing from voodoocraft.mixins.json: {sorted(missing_listed)}")
                listed_client = set(mixin_cfg.get("client", []))
                missing_client = EXPECTED_CLIENT_MIXINS - listed_client
                if missing_client:
                    errors.append(f"client mixins missing from voodoocraft.mixins.json: {sorted(missing_client)}")
            except json.JSONDecodeError as exc:
                errors.append(f"invalid JSON in voodoocraft.mixins.json: {exc}")

        for mixin_name in sorted(EXPECTED_MIXINS):
            cls_path = f"com/voodoocraft/mixin/{mixin_name}.class"
            if cls_path not in name_set:
                errors.append(f"missing compiled mixin class: {cls_path}")

        for mixin_name in sorted(EXPECTED_CLIENT_MIXINS):
            cls_path = f"com/voodoocraft/mixin/{mixin_name.replace('.', '/')}.class"
            if cls_path not in name_set:
                errors.append(f"missing compiled client mixin class: {cls_path}")

        # 5. Textures: 14x 32x32 RGBA item PNGs and 7x 16x16 RGBA block PNGs
        for png in sorted(EXPECTED_ITEM_PNGS):
            if png not in name_set:
                errors.append(f"missing item texture: {png}")
            else:
                issue = check_png_rgba(zf.read(png), 32)
                if issue:
                    errors.append(f"{png}: {issue}")

        for png in sorted(EXPECTED_BLOCK_PNGS):
            if png not in name_set:
                errors.append(f"missing block texture: {png}")
            else:
                issue = check_png_rgba(zf.read(png), 16)
                if issue:
                    errors.append(f"{png}: {issue}")

        # 5b. Ward Table, Voodoo Altar tier models, & Voodoo Grimoire model/resource JSONs
        extra_jsons = set(EXPECTED_WARD_TABLE_JSONS)
        extra_jsons.add("assets/voodoocraft/models/block/voodoo_altar_tier1.json")
        extra_jsons.add("assets/voodoocraft/models/block/voodoo_altar_tier2.json")
        extra_jsons.add("assets/voodoocraft/models/block/voodoo_altar_tier3.json")
        extra_jsons.add("assets/voodoocraft/models/item/voodoo_grimoire.json")
        if mc_version != "1.21.1":
            extra_jsons.add("assets/voodoocraft/items/ward_table.json")
            extra_jsons.add("assets/voodoocraft/items/voodoo_grimoire.json")
        for json_path in sorted(extra_jsons):
            if json_path not in name_set:
                errors.append(f"missing resource JSON: {json_path}")
                continue
            try:
                json.loads(zf.read(json_path).decode("utf-8"))
            except json.JSONDecodeError as exc:
                errors.append(f"{json_path}: invalid JSON: {exc}")

        # 6. Recipes (8 shaped + 1 shapeless; legacy object ingredients on 1.21.1, modern strings on >=1.21.11)
        for recipe_path in sorted(EXPECTED_RECIPES):
            if recipe_path not in name_set:
                errors.append(f"missing recipe: {recipe_path}")
                continue
            try:
                recipe = json.loads(zf.read(recipe_path).decode("utf-8"))
                recipe_type = recipe.get("type", "")
                if recipe_type == "minecraft:crafting_shapeless":
                    ingredients = recipe.get("ingredients", [])
                    if not isinstance(ingredients, list) or not ingredients:
                        errors.append(f"{recipe_path}: empty shapeless recipe ingredients list")
                        continue
                    for idx, ing in enumerate(ingredients):
                        if mc_version == "1.21.1" and not isinstance(ing, dict):
                            errors.append(
                                f"{recipe_path}: ingredient[{idx}] expected legacy 1.21.1 object, got {type(ing).__name__}"
                            )
                        elif mc_version != "1.21.1" and not isinstance(ing, str):
                            errors.append(
                                f"{recipe_path}: ingredient[{idx}] expected modern string, got {type(ing).__name__}"
                            )
                else:
                    keys = recipe.get("key", {})
                    if not keys:
                        errors.append(f"{recipe_path}: empty recipe key map")
                        continue
                    sample_val = next(iter(keys.values()))
                    if mc_version == "1.21.1" and not isinstance(sample_val, dict):
                        errors.append(f"{recipe_path}: expected legacy 1.21.1 object key, got {type(sample_val).__name__}")
                    elif mc_version != "1.21.1" and not isinstance(sample_val, str):
                        errors.append(f"{recipe_path}: expected modern string key, got {type(sample_val).__name__}")
            except json.JSONDecodeError as exc:
                errors.append(f"{recipe_path}: invalid JSON: {exc}")

        # 7. Advancements (9 total; root background format check for 1.21.1 vs >=1.21.11)
        for adv_path in sorted(EXPECTED_ADVANCEMENTS):
            if adv_path not in name_set:
                errors.append(f"missing advancement: {adv_path}")
                continue
            try:
                adv = json.loads(zf.read(adv_path).decode("utf-8"))
                if adv_path.endswith("/root.json"):
                    bg = adv.get("display", {}).get("background", "")
                    if mc_version == "1.21.1" and not bg.endswith(".png"):
                        errors.append(f"root advancement background on 1.21.1 should end with .png, got {bg!r}")
                    elif mc_version != "1.21.1" and bg.endswith(".png"):
                        errors.append(f"root advancement background on {mc_version} should not end with .png, got {bg!r}")
            except json.JSONDecodeError as exc:
                errors.append(f"{adv_path}: invalid JSON: {exc}")

        # 8. English localization
        lang_path = "assets/voodoocraft/lang/en_us.json"
        if lang_path not in name_set:
            errors.append(f"missing {lang_path}")
        else:
            try:
                lang_data = json.loads(zf.read(lang_path).decode("utf-8"))
                if not isinstance(lang_data, dict) or not lang_data:
                    errors.append(f"{lang_path}: empty or non-object JSON")
            except json.JSONDecodeError as exc:
                errors.append(f"{lang_path}: invalid JSON: {exc}")

    return errors


def main() -> int:
    repo_root = Path(__file__).resolve().parent.parent
    props = read_gradle_properties(repo_root / "gradle.properties")
    mod_id = props.get("mod.id", "voodoocraft")
    mod_version = props.get("mod.version")
    if not mod_version:
        print("ERROR: mod.version not found in gradle.properties", file=sys.stderr)
        return 1

    jars_dir = repo_root / "build" / "libs" / "all"
    if not jars_dir.is_dir():
        print(f"ERROR: JAR directory does not exist: {jars_dir}", file=sys.stderr)
        return 1

    print(f"Verifying 12 VoodooCraft {mod_version} JARs in {jars_dir}...")
    all_errors: dict[str, list[str]] = {}

    for mc_version, loader, expected_major in TARGETS:
        jar_name = f"{mod_id}-{mod_version}+{mc_version}-{loader}.jar"
        jar_path = jars_dir / jar_name
        errors = verify_jar(jar_path, mc_version, loader, expected_major)
        size = jar_path.stat().st_size if jar_path.is_file() else 0
        status = "PASS" if not errors else "FAIL"
        print(f"  [{status}] {jar_name} ({size:,} bytes, Java {expected_major - 44} / major {expected_major})")
        if errors:
            all_errors[jar_name] = errors
            for err in errors:
                print(f"         - {err}", file=sys.stderr)

    if all_errors:
        print(f"\nFAILED: {len(all_errors)}/12 JAR(s) failed verification.", file=sys.stderr)
        return 1

    print("\nSUCCESS: All 12/12 JARs passed full integrity verification.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
