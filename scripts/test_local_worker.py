#!/usr/bin/env python3
"""Fast tests for the local rendering worker; no FFmpeg install required."""
import importlib.util, json, tempfile, unittest
from unittest.mock import patch, Mock
from pathlib import Path
spec=importlib.util.spec_from_file_location("marceline_worker",Path(__file__).parents[1]/"workers/local_manifest_renderer.py")
worker=importlib.util.module_from_spec(spec);spec.loader.exec_module(worker)

class WorkerContractTests(unittest.TestCase):
    def test_valid_manifest_and_relative_asset(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"manifest.json";p.write_text(json.dumps({"shots":[{"image":"shot.png","duration_seconds":2}]}))
            self.assertEqual(len(worker.load_manifest(p)["shots"]),1)
    def test_image_path_escape_rejected_during_render(self):
        with tempfile.TemporaryDirectory() as td:
            root=Path(td);outside=root/"outside.png";outside.write_bytes(b"fake")
            manifest=root/"m.json";manifest.write_text(json.dumps({"shots":[{"image":"../outside.png","duration_seconds":1}]}))
            with patch.object(worker.shutil,"which",return_value="/usr/bin/ffmpeg"):
                with self.assertRaises(worker.WorkerError):worker.render(manifest,root/"out.mp4")

    def test_output_inside_manifest_asset_directory_rejected(self):
        with tempfile.TemporaryDirectory() as td:
            root=Path(td);img=root/"shot.png";img.write_bytes(b"fake")
            manifest=root/"m.json";manifest.write_text(json.dumps({"shots":[{"image":"shot.png","duration_seconds":1}]}))
            with patch.object(worker.shutil,"which",return_value="/usr/bin/ffmpeg"):
                with self.assertRaises(worker.WorkerError):worker.render(manifest,root/"out.mp4")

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
    def test_ffprobe_qc_accepts_valid_video_metadata(self):
        metadata={"format":{"duration":"3.2","size":"2048"},"streams":[{"codec_type":"video","codec_name":"h264","width":1280,"height":720}]}
        result=Mock(returncode=0,stdout=json.dumps(metadata),stderr="")
        with patch.object(worker.shutil,"which",return_value="/usr/bin/ffprobe"), patch.object(worker.subprocess,"run",return_value=result):
            qc=worker.validate_output(Path("video.mp4"))
        self.assertEqual(qc["status"],"passed")
        self.assertEqual(qc["duration_seconds"],3.2)
        self.assertEqual(qc["video_codec"],"h264")
    def test_ffprobe_qc_rejects_audio_only_file(self):
        metadata={"format":{"duration":"3.2","size":"2048"},"streams":[{"codec_type":"audio"}]}
        result=Mock(returncode=0,stdout=json.dumps(metadata),stderr="")
        with patch.object(worker.shutil,"which",return_value="/usr/bin/ffprobe"), patch.object(worker.subprocess,"run",return_value=result):
            with self.assertRaises(worker.WorkerError): worker.validate_output(Path("audio.mp4"))
    def test_ffprobe_qc_rejects_invalid_duration(self):
        metadata={"format":{"duration":"0","size":"2048"},"streams":[{"codec_type":"video","width":1280,"height":720}]}
        result=Mock(returncode=0,stdout=json.dumps(metadata),stderr="")
        with patch.object(worker.shutil,"which",return_value="/usr/bin/ffprobe"), patch.object(worker.subprocess,"run",return_value=result):
            with self.assertRaises(worker.WorkerError): worker.validate_output(Path("bad.mp4"))
    def test_qc_rejects_duration_that_differs_from_plan(self):
        metadata={"format":{"duration":"10.96","size":"2048"},"streams":[{"codec_type":"video","width":1280,"height":720}]}
        result=Mock(returncode=0,stdout=json.dumps(metadata),stderr="")
        with patch.object(worker.shutil,"which",return_value="/usr/bin/ffprobe"), patch.object(worker.subprocess,"run",return_value=result):
            with self.assertRaises(worker.WorkerError): worker.validate_output(Path("long.mp4"),expected_duration=8)
    def test_sha256_known_vector(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"sample";p.write_bytes(b"abc")
            self.assertEqual(worker.sha256_file(p),"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
if __name__=="__main__":unittest.main()
