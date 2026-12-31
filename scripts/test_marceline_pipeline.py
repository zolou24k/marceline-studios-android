#!/usr/bin/env python3
"""Source-level contract checks; not a substitute for Android/JVM or backend integration tests."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
registry = (ROOT / "app/src/main/java/studio/marceline/app/StudioPluginRegistry.java").read_text()
pipeline = (ROOT / "app/src/main/java/studio/marceline/app/ProductionPipeline.java").read_text()
qc = (ROOT / "app/src/main/java/studio/marceline/app/VideoQualityGate.java").read_text()
manifest = (ROOT / "app/src/main/java/studio/marceline/app/ShotManifest.java").read_text()
journal = (ROOT / "app/src/main/java/studio/marceline/app/PersistentProductionJournal.java").read_text()
activity = (ROOT / "app/src/main/java/studio/marceline/app/MainActivity.java").read_text()
schema = json.loads((ROOT / "schemas/marceline-plugin.schema.json").read_text())

for category in ["RESEARCH", "TEXT_MODEL", "IMAGE_GENERATION", "VIDEO_GENERATION", "AUDIO",
                 "EDITING_RENDER", "ANALYSIS_QC", "STORAGE", "ANALYTICS", "RELEASE"]:
    assert category in registry, f"plugin category missing: {category}"
assert "zeroCostMode = true" in registry
assert "Zero-cost policy blocks paid, quota, or unknown enabled plugins" in registry
assert "Social release plugins remain locked" in registry
assert "MAX_ATTEMPTS_PER_STAGE=3" in pipeline
assert "idempotencyKey" in pipeline and "isCapsuleEligible" in pipeline
assert "releaseApproved" in pipeline and "allowPaidFallback" in pipeline
assert "sha256" in qc and "fullBackendQcPassed" in qc
assert "duplicateDetected" in qc and "rightsMetadataPresent" in qc
assert "continuityReference" in pipeline and "targetDurationSeconds" in manifest
assert "SharedPreferences" in journal and ".commit()" in journal
assert "idempotencyKey" in journal and "claimNext()" in journal
assert "MAX_JOB_ATTEMPTS = 3" in journal and "RETRY_WAIT" in journal
assert "checkpoint" in journal and "JobState.COMPLETE" in journal
assert "showProductionJournal" in activity and "Autopilot.runNow" in activity
worker = (ROOT / "app/src/main/java/studio/marceline/app/ProductionWorker.java").read_text()
assert 'claimNext("video")' in worker and "journal.finish" in worker
assert "capsuleEligibleCount() {return 0;}" in journal, "Queue records must never count as finished capsule videos"
assert schema["properties"]["category"]["enum"]
assert schema["properties"]["permissions"]["items"]["enum"]
assert schema["properties"]["costPolicy"]["properties"]["mode"]["enum"]
print("Pipeline contracts passed: plugin types, $0 default, paid/release gates, retry cap, idempotency, capsule QC, checksum, shot continuity, durable local journal, idempotent enqueue, retry and checkpoint policy.")
