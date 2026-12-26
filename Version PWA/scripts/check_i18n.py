#!/usr/bin/env python3
"""Guards the PWA's i18n.js against the exact bug this script was added for: a translation key
used in js/app.js (or another PWA script) that silently falls through to displaying the raw key
in the UI, because it does not exist anywhere in window.I18N — not even in the English fallback
that window.t() relies on.

Run from anywhere; paths are resolved relative to this script's location. Exits non-zero (and
prints what's wrong) on any check failure, so it can gate a CI job (see .github/workflows/pages.yml).

Checks:
1. Every key referenced via t('key') in Version PWA/js/*.js (except i18n.js itself, which is
   data, not usage) exists in I18N.en — the fallback window.t() uses for a locale missing a key.
2. Every one of those used keys exists in *every* locale table of I18N, not just English — so a
   locale accidentally left out by a future manual edit is caught here instead of in production.
3. Key parity between the PWA and the Android app's default strings.xml for the text they share:
   every Android string key has a PWA counterpart, and every PWA key has an Android counterpart,
   except the small, explicit PWA_ONLY_KEYS allowlist below (install-banner text has no Android
   equivalent — Android doesn't need a browser install banner).
"""
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

PWA_DIR = Path(__file__).resolve().parent.parent
REPO_ROOT = PWA_DIR.parent

# Keys that exist only in the PWA, with no Android strings.xml counterpart, by design.
PWA_ONLY_KEYS = {
    "install_banner_text",
    "install_banner_action",
    "install_banner_ios_hint",
}

# t('key') or t("key") — not preceded by a word character or a dot, so this doesn't match an
# unrelated call that merely ends in "t(" (e.g. document.createElement('div'), ctx.getContext('2d')).
T_CALL_RE = re.compile(r"(?<![\w.])t\(\s*(['\"])([A-Za-z0-9_]+)\1")


def load_i18n():
    text = (PWA_DIR / "js" / "i18n.js").read_text(encoding="utf-8")
    marker = "window.I18N = "
    start = text.index(marker) + len(marker)
    obj, _ = json.JSONDecoder().raw_decode(text, start)
    return obj


def load_android_keys():
    tree = ET.parse(REPO_ROOT / "app" / "src" / "main" / "res" / "values" / "strings.xml")
    return {el.get("name") for el in tree.getroot().findall("string")}


def used_keys():
    keys = set()
    for js_file in (PWA_DIR / "js").glob("*.js"):
        if js_file.name == "i18n.js":
            continue
        text = js_file.read_text(encoding="utf-8")
        for match in T_CALL_RE.finditer(text):
            keys.add(match.group(2))
    return keys


def main():
    errors = []

    i18n = load_i18n()
    locales = list(i18n.keys())
    if "en" not in i18n:
        errors.append("i18n.js has no 'en' locale table at all — nothing can fall back.")
        print("\n".join(errors), file=sys.stderr)
        return 1

    keys_in_use = used_keys()

    missing_from_en = sorted(k for k in keys_in_use if k not in i18n["en"])
    if missing_from_en:
        errors.append(
            "Keys used via t(...) but missing from I18N.en (window.t() would show the raw key): "
            + ", ".join(missing_from_en)
        )

    for locale in locales:
        if locale == "en":
            continue
        missing = sorted(k for k in keys_in_use if k not in i18n[locale])
        if missing:
            errors.append(f"Keys used via t(...) but missing from I18N.{locale}: " + ", ".join(missing))

    android_keys = load_android_keys()
    pwa_en_keys = set(i18n["en"].keys())

    android_only = sorted((android_keys - pwa_en_keys) - PWA_ONLY_KEYS)
    if android_only:
        errors.append(
            "Keys present in Android's values/strings.xml but missing from the PWA's I18N.en: "
            + ", ".join(android_only)
        )

    pwa_only_unexpected = sorted((pwa_en_keys - android_keys) - PWA_ONLY_KEYS)
    if pwa_only_unexpected:
        errors.append(
            "Keys present in the PWA's I18N.en with no Android counterpart and not in "
            "PWA_ONLY_KEYS (add them to the allowlist in this script if that's intentional): "
            + ", ".join(pwa_only_unexpected)
        )

    if errors:
        print("i18n check FAILED:\n", file=sys.stderr)
        for e in errors:
            print(f"- {e}\n", file=sys.stderr)
        return 1

    print(f"i18n check OK — {len(keys_in_use)} keys used, {len(locales)} locales, Android/PWA key parity holds.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
