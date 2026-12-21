#!/usr/bin/env python3
"""
Verifies bundled Android assets, Arabic fonts, launcher icons, permissions,
and automatic zero-config SpeechRecognizer recitation setup.
"""
import pathlib
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent


def check_exists(rel_path: str, errors: list[str]) -> None:
    path = ROOT / rel_path
    if not path.exists() or path.stat().st_size == 0:
        errors.append(f"Missing or empty required file: {rel_path}")


def main() -> int:
    errors: list[str] = []

    # 1. Bundled Arabic fonts
    for font in [
        "app/src/main/res/font/amiri_quran.ttf",
        "app/src/main/res/font/amiri.ttf",
        "app/src/main/res/font/scheherazade_new.ttf",
        "app/src/main/res/font/cairo.ttf",
        "app/src/main/res/font/noto_naskh_arabic.ttf",
    ]:
        check_exists(font, errors)

    # 2. Generated artwork drawables
    for drawable in [
        "app/src/main/res/drawable/ic_app_logo.jpg",
        "app/src/main/res/drawable/img_islamic_pattern_banner.jpg",
        "app/src/main/res/drawable/img_library_header.jpg",
        "app/src/main/res/drawable/img_recitation_sanctuary.jpg",
    ]:
        check_exists(drawable, errors)

    # 3. Adaptive & raster launcher icons across densities
    for density in ["mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]:
        check_exists(f"app/src/main/res/mipmap-{density}/ic_launcher.png", errors)
        check_exists(f"app/src/main/res/mipmap-{density}/ic_launcher_round.png", errors)

    # 4. AndroidManifest.xml declares RECORD_AUDIO
    manifest_path = ROOT / "app/src/main/AndroidManifest.xml"
    if not manifest_path.exists():
        errors.append("Missing app/src/main/AndroidManifest.xml")
    else:
        tree = ET.parse(manifest_path)
        root_el = tree.getroot()
        ns = {"android": "http://schemas.android.com/apk/res/android"}
        permissions = {
            el.attrib.get(f"{{{ns['android']}}}name")
            for el in root_el.findall("uses-permission")
        }
        if "android.permission.RECORD_AUDIO" not in permissions:
            errors.append("AndroidManifest.xml is missing android.permission.RECORD_AUDIO")

    # 5. ProxyConfig & SpeechRecitationEngine automatic zero-config checks
    proxy_path = ROOT / "app/src/main/java/com/example/audio/ProxyConfig.kt"
    if not proxy_path.exists():
        errors.append("Missing ProxyConfig.kt")
    else:
        proxy_src = proxy_path.read_text(encoding="utf-8")
        if 'const val RECITATION_ENDPOINT: String = ""' not in proxy_src:
            errors.append("ProxyConfig.RECITATION_ENDPOINT must default to empty string for auto local STT")

    engine_path = ROOT / "app/src/main/java/com/example/audio/SpeechRecitationEngine.kt"
    if not engine_path.exists():
        errors.append("Missing SpeechRecitationEngine.kt")
    else:
        engine_src = engine_path.read_text(encoding="utf-8")
        for token in [
            "SpeechRecognizer",
            '"ar-SA"',
            "EXTRA_PARTIAL_RESULTS",
            "onPartialResults",
            "onResults",
            "ProxyConfig.resolveEngineMode",
        ]:
            if token not in engine_src:
                errors.append(f"SpeechRecitationEngine.kt missing required token: {token}")

    if errors:
        print("Asset verification FAILED:")
        for e in errors:
            print(f" - {e}")
        return 1

    print("Asset & recitation configuration verification PASSED (100%).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
