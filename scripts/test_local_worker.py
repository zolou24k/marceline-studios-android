#!/usr/bin/env python3
"""Fast tests for the local rendering worker; no FFmpeg install required."""
import importlib.util, json, tempfile, unittest
from pathlib import Path
spec=importlib.util.spec_from_file_location("marceline_worker",Path(__file__).parents[1]/"workers/local_manifest_renderer.py")
worker=importlib.util.module_from_spec(spec);spec.loader.exec_module(worker)

class WorkerContractTests(unittest.TestCase):
    def test_valid_manifest_and_relative_asset(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"manifest.json";p.write_text(json.dumps({"shots":[{"image":"shot.png","duration_seconds":2}]}))
            self.assertEqual(len(worker.load_manifest(p)["shots"]),1)
    def test_empty_shots_rejected(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"m.json";p.write_text('{"shots":[]}')
            with self.assertRaises(worker.WorkerError):worker.load_manifest(p)
    def test_missing_image_field_rejected(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"m.json";p.write_text('{"shots":[{"duration_seconds":1}]}')
            with self.assertRaises(worker.WorkerError):worker.load_manifest(p)
    def test_nonpositive_duration_rejected(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"m.json";p.write_text('{"shots":[{"image":"x.png","duration_seconds":0}]}')
            with self.assertRaises(worker.WorkerError):worker.load_manifest(p)
    def test_sha256_known_vector(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"sample";p.write_bytes(b"abc")
            self.assertEqual(worker.sha256_file(p),"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
if __name__=="__main__":unittest.main()
