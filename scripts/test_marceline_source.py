#!/usr/bin/env python3
"""Fast source-level guardrails for the Marceline Android starter app."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app/src/main/java/studio/marceline/app"
main = (JAVA / "MainActivity.java").read_text(encoding="utf-8")
capsule = (JAVA / "VideoCapsuleStore.java").read_text(encoding="utf-8")
cloud = (JAVA / "SupabaseStudioClient.java").read_text(encoding="utf-8")
manifest = ROOT / "app/src/main/AndroidManifest.xml"

# Guard against the specific malformed escaped newlines that broke javac before.
assert not re.search(r";\\\\n\\s+[A-Za-z]", main), "literal escaped newline found between Java statements"
assert not re.search(r"\\\\n\\s+private\\s", main), "literal escaped newline found before method declaration"

# Core product surfaces and 4,000-asset limit must remain present.
assert "channelPerformance" in main and "youtube_views" in main and "facebook_views" in main
assert "showCapsule" in main and "importCapsuleVideo" in main
assert "TARGET_CAPACITY = 4000" in capsule
assert "ACTION_OPEN_DOCUMENT" in main
assert "create-production-job" in cloud
assert "AndroidKeyStore" in cloud and "AES/GCM/NoPadding" in cloud

# Client may contain only a publishable key, never privileged backend/provider secrets.
assert "sb_publishable_" in cloud
for forbidden in ("service_role", "SUPABASE_SERVICE_ROLE_KEY", "OPENAI_API_KEY", "GROQ_API_KEY"):
    assert forbidden not in cloud, f"privileged secret marker found in Android client: {forbidden}"

# Manifest must parse as XML and preserve internet access for HTTPS API calls.
root = ET.parse(manifest).getroot()
android_ns = "{http://schemas.android.com/apk/res/android}"
permissions = {node.attrib.get(android_ns + "name") for node in root.findall("uses-permission")}
assert "android.permission.INTERNET" in permissions
assert root.find("application") is not None

print("Marceline source guardrails passed: dashboard, channel metrics, 4k capsule, encrypted cloud auth, no embedded privileged keys, valid manifest.")
