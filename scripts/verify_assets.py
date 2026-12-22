#!/usr/bin/env python3
"""
Verifies all 7 official bundled assets, adaptive launcher icons, AndroidManifest
security flags, local SpeechRecognizer partial-results + dynamic offline check,
Dispatchers.Default matching, Huruf Muqatta'at mapping, and absence of prohibited
legacy tokens or raw filenames in UI strings.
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

    # 1. All 7 official bundled assets
    for asset in [
        "app/src/main/assets/digital-khatt-15-lines.db",
        "app/src/main/assets/digital-khatt-v2.db",
        "app/src/main/assets/DigitalKhattQuranicV1.otf",
        "app/src/main/assets/ar-tafsir-muyassar.db",
        "app/src/main/assets/arabic-al-mukhtasar-in-interpreting-the-noble-quran.db",
        "app/src/main/assets/phrases.json",
        "app/src/main/assets/phrase_verses.json",
    ]:
        check_exists(asset, errors)

    # 2. Adaptive & raster launcher icons across densities
    for icon_xml in [
        "app/src/main/res/drawable/ic_launcher_background.xml",
        "app/src/main/res/drawable/ic_launcher_foreground.xml",
        "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
        "app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml",
    ]:
        check_exists(icon_xml, errors)

    for density in ["mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]:
        check_exists(f"app/src/main/res/mipmap-{density}/ic_launcher.png", errors)
        check_exists(f"app/src/main/res/mipmap-{density}/ic_launcher_round.png", errors)

    # Verify Islamic icon palette in drawable XMLs
    bg_xml = (ROOT / "app/src/main/res/drawable/ic_launcher_background.xml").read_text(encoding="utf-8")
    fg_xml = (ROOT / "app/src/main/res/drawable/ic_launcher_foreground.xml").read_text(encoding="utf-8")
    if "#14452F" not in bg_xml:
        errors.append("ic_launcher_background.xml missing emerald green #14452F")
    if "#D4AF37" not in fg_xml or "#FAF6EE" not in fg_xml:
        errors.append("ic_launcher_foreground.xml missing gold #D4AF37 or cream #FAF6EE")

    # 3. AndroidManifest.xml declares RECORD_AUDIO, ACCESS_NETWORK_STATE and disables cleartext traffic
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
        for perm in ["android.permission.RECORD_AUDIO", "android.permission.ACCESS_NETWORK_STATE"]:
            if perm not in permissions:
                errors.append(f"AndroidManifest.xml is missing {perm}")

        app_el = root_el.find("application")
        cleartext = app_el.attrib.get(f"{{{ns['android']}}}usesCleartextTraffic") if app_el is not None else None
        if cleartext != "false":
            errors.append('AndroidManifest.xml must set android:usesCleartextTraffic="false"')

    # 4. Removed legacy files must not exist
    for forbidden_file in [
        "app/src/main/java/com/example/audio/ProxyConfig.kt",
        "app/src/main/java/com/example/data/QuranApiClient.kt",
        "app/src/main/java/com/example/data/QuranContentData.kt",
    ]:
        if (ROOT / forbidden_file).exists():
            errors.append(f"Forbidden legacy file still exists: {forbidden_file}")

    # 5. SpeechRecitationEngine checks
    engine_path = ROOT / "app/src/main/java/com/example/audio/SpeechRecitationEngine.kt"
    engine_src = engine_path.read_text(encoding="utf-8")
    for token in [
        "SpeechRecognizer",
        "EXTRA_PARTIAL_RESULTS",
        "onPartialResults",
        "onResults",
        "EXTRA_PREFER_OFFLINE",
        "NET_CAPABILITY_VALIDATED",
    ]:
        if token not in engine_src:
            errors.append(f"SpeechRecitationEngine.kt missing required token: {token}")

    # 6. ArabicFuzzyMatcher, RealTimeRecitationTracker, AudioRecitationPlayer & Auto-Jump checks
    matcher_src = (ROOT / "app/src/main/java/com/example/audio/ArabicFuzzyMatcher.kt").read_text(encoding="utf-8")
    for token in ["0.70f", "قاف", "صاد", "نون", "كهيعص", "عسق", "طسم", "صلوه", "العلمين", "الكتب"]:
        if token not in matcher_src:
            errors.append(f"ArabicFuzzyMatcher.kt missing required token: {token}")

    tracker_src = (ROOT / "app/src/main/java/com/example/audio/RealTimeRecitationTracker.kt").read_text(encoding="utf-8")
    for token in ["DEFAULT_WINDOW_SIZE = 5", "DEFAULT_REQUIRED_STABLE_PARTIALS = 1", "trySmartBacktrackInCurrentAyah", "hadSkipError"]:
        if token not in tracker_src:
            errors.append(f"RealTimeRecitationTracker.kt missing required token: {token}")

    player_src = (ROOT / "app/src/main/java/com/example/audio/AudioRecitationPlayer.kt").read_text(encoding="utf-8")
    if "CONTINUOUS_REPEAT" not in player_src:
        errors.append("AudioRecitationPlayer.kt missing CONTINUOUS_REPEAT")

    helper_src = (ROOT / "app/src/main/java/com/example/data/AssetDatabaseHelper.kt").read_text(encoding="utf-8")
    if "findAyahBySpokenPhrase" not in helper_src:
        errors.append("AssetDatabaseHelper.kt missing findAyahBySpokenPhrase")

    # 7. MainViewModel checks (Dispatchers.Default)
    vm_src = (ROOT / "app/src/main/java/com/example/ui/MainViewModel.kt").read_text(encoding="utf-8")
    if "Dispatchers.Default" not in vm_src:
        errors.append("MainViewModel.kt must run voice matching on Dispatchers.Default")

    # 8. Scan app/src/main/java for prohibited tokens
    forbidden_tokens = [
        "api.quran.com",
        "Alafasy_128kbps",
        "alafasy",
        "groqApiKey",
        "GROQ_WHISPER",
        "ProxyConfig",
        "WebView(",
        "WebViewClient",
    ]
    for kt_file in (ROOT / "app/src/main/java").rglob("*.kt"):
        text = kt_file.read_text(encoding="utf-8")
        for token in forbidden_tokens:
            if token.lower() in text.lower():
                errors.append(f"Forbidden token '{token}' found in {kt_file.relative_to(ROOT)}")

    # 9. Verify no raw technical filenames/codes leak into UI screens
    ui_forbidden = [
        "digital-khatt",
        "DigitalKhattQuranicV1",
        "phrases.json",
        "phrase_verses.json",
        "SpeechRecognizer",
        "ar-SA",
    ]
    for ui_file in (ROOT / "app/src/main/java/com/example/ui/screens").rglob("*.kt"):
        text = ui_file.read_text(encoding="utf-8")
        for token in ui_forbidden:
            if token in text:
                errors.append(f"Technical string '{token}' leaked into UI file {ui_file.relative_to(ROOT)}")

    if errors:
        print("Asset & policy verification FAILED:")
        for e in errors:
            print(f" - {e}")
        return 1

    print("All 7 official assets, UI cleanliness, icons, SpeechRecognizer, and smart matcher checks PASSED.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
