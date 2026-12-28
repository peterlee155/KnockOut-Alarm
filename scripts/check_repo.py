"""Portable static checks; these complement (not replace) Android compilation/tests."""
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
manifest = ET.parse(root / "app/src/main/AndroidManifest.xml").getroot()
ns = "{http://schemas.android.com/apk/res/android}"
gradle = (root / "app/build.gradle.kts").read_text(encoding="utf-8")
namespace = re.search(r'namespace\s*=\s*"([^"]+)"', gradle).group(1)
sources = root / "app/src/main/java"
for node in manifest.iter():
    if node.tag not in {"activity", "receiver", "service"}:
        continue
    name = node.attrib.get(ns + "name", "")
    name = namespace + name if name.startswith(".") else name
    source = sources.joinpath(*name.split(".")).with_suffix(".kt")
    assert source.is_file(), f"Manifest component has no source: {name}"
    code = source.read_text(encoding="utf-8")
    expected = name.rsplit(".", 1)[0]
    assert re.search(r"^package\s+" + re.escape(expected) + r"\s*$", code, re.M), name

assert 'debugConfig' not in gradle, "Custom missing debug keystore"
assert 'BuildConfig.DEBUG' in (sources / "com/aistudio/knockoutalarm/ai/GeminiCoachService.kt").read_text(), "Direct AI key must be debug-only"
assert 'fallbackToDestructiveMigration' not in (sources / "com/aistudio/knockoutalarm/data/AlarmRepository.kt").read_text(), "Destructive fallback"
for path in ("AGENTS.md", "README.md", "CLAUDE.md", "gradlew", "gradlew.bat", "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties"):
    assert (root / path).is_file(), f"Missing project file: {path}"
try:
    tracked = subprocess.check_output(["git", "ls-files"], cwd=root, text=True, stderr=subprocess.DEVNULL).splitlines()
except (OSError, subprocess.CalledProcessError):
    tracked = []
for path in tracked:
    assert Path(path).name not in {".env", "local.properties", "google-services.json"}, f"Sensitive tracked configuration: {path}"
    assert not path.endswith((".jks", ".keystore")), f"Tracked signing key: {path}"
print("Static project checks passed (manifest, debug signing, source boundaries, required files).")
