#!/usr/bin/env python3
"""Tests for durable local job runner; uses mocked rendering."""
import importlib.util, tempfile, unittest, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parents[1] / 'workers'))
from unittest.mock import patch
spec=importlib.util.spec_from_file_location("job_runner",Path(__file__).parents[1]/"workers/local_job_runner.py")
runner=importlib.util.module_from_spec(spec);spec.loader.exec_module(runner)

class JobQueueTests(unittest.TestCase):
    def test_enqueue_is_idempotent_and_persisted(self):
        with tempfile.TemporaryDirectory() as td:
            q=runner.JobQueue(Path(td)/"jobs.db")
            jid=q.enqueue(Path("manifest.json"),Path("out.mp4"),"stable-id")
            q.enqueue(Path("manifest.json"),Path("out.mp4"),"stable-id")
            with self.assertRaises(runner.WorkerError):
                q.enqueue(Path("other.json"),Path("out.mp4"),"stable-id")
            self.assertEqual(jid,"stable-id");self.assertEqual(len(q.list()),1)
            self.assertEqual(q.list()[0]["status"],"queued")
    def test_finish_rejects_unclaimed_job(self):
        with tempfile.TemporaryDirectory() as td:
            q=runner.JobQueue(Path(td)/"jobs.db");jid=q.enqueue(Path("m.json"),Path("out.mp4"))
            with self.assertRaises(runner.WorkerError): q.finish(jid,True)
            self.assertEqual(q.list()[0]["status"],"queued")

    def test_successful_job_is_completed(self):
        with tempfile.TemporaryDirectory() as td:
            q=runner.JobQueue(Path(td)/"jobs.db");jid=q.enqueue(Path("m.json"),Path("out.mp4"))
            with patch.object(runner,"render",return_value={"status":"rendered","qc":{"status":"passed"}}):
                result=q.run_one()
            self.assertEqual(result["status"],"complete")
            self.assertEqual(q.list()[0]["status"],"complete")
            self.assertEqual(q.list()[0]["checkpoint"],"rendered")
    def test_failure_retries_then_stops_after_three(self):
        with tempfile.TemporaryDirectory() as td:
            q=runner.JobQueue(Path(td)/"jobs.db");q.enqueue(Path("missing.json"),Path("out.mp4"))
            with patch.object(runner,"render",side_effect=RuntimeError("test failure")):
                for _ in range(3):self.assertEqual(q.run_one()["status"],"failed_attempt")
            job=q.list()[0]
            self.assertEqual(job["attempts"],3);self.assertEqual(job["status"],"failed")
            self.assertEqual(q.run_one()["status"],"idle")
    def test_interrupted_job_is_recovered_after_lease(self):
        with tempfile.TemporaryDirectory() as td:
            q=runner.JobQueue(Path(td)/"jobs.db");q.enqueue(Path("m.json"),Path("out.mp4"));q.claim()
            self.assertIsNone(q.claim())  # lease still held
            with patch.object(runner,"LEASE_SECONDS",-1):
                self.assertEqual(q.claim()["attempts"],2)
    def test_no_jobs_returns_idle(self):
        with tempfile.TemporaryDirectory() as td:
            self.assertEqual(runner.JobQueue(Path(td)/"jobs.db").run_one()["status"],"idle")
if __name__=="__main__":unittest.main()
