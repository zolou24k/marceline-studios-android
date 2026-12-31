#!/usr/bin/env python3
"""Durable local worker queue for Marceline render manifests.

This is a host-side prototype backed by SQLite. It executes local still-image
render jobs, not AI generation or Supabase-dispatched cloud jobs.
"""
from __future__ import annotations
import argparse, json, sqlite3, time, uuid
from pathlib import Path
from local_manifest_renderer import render, WorkerError

# Longer than the renderer's 900 s FFmpeg timeout, so a live render is never taken over.
LEASE_SECONDS=1800

class JobQueue:
    def __init__(self, db_path: Path):
        self.db_path=Path(db_path)
        self.db_path.parent.mkdir(parents=True,exist_ok=True)
        with self.connect() as db:
            db.execute("""CREATE TABLE IF NOT EXISTS jobs(
                id TEXT PRIMARY KEY, manifest TEXT NOT NULL, output TEXT NOT NULL,
                status TEXT NOT NULL, attempts INTEGER NOT NULL DEFAULT 0,
                checkpoint TEXT NOT NULL DEFAULT 'queued', error TEXT NOT NULL DEFAULT '',
                created REAL NOT NULL, updated REAL NOT NULL)""")
    def connect(self):
        db=sqlite3.connect(self.db_path,timeout=30)
        db.row_factory=sqlite3.Row
        return db
    def enqueue(self, manifest: Path, output: Path, job_id: str|None=None) -> str:
        jid=job_id or str(uuid.uuid4());now=time.time()
        manifest_path=str(manifest.resolve()); output_path=str(output.resolve())
        with self.connect() as db:
            existing=db.execute("SELECT manifest,output FROM jobs WHERE id=?",(jid,)).fetchone()
            if existing:
                if existing["manifest"]!=manifest_path or existing["output"]!=output_path:
                    raise WorkerError("Idempotency key already belongs to a different manifest/output pair.")
                return jid
            db.execute("INSERT INTO jobs(id,manifest,output,status,checkpoint,created,updated) VALUES(?,?,?,'queued','queued',?,?)",
                       (jid,manifest_path,output_path,now,now))
        return jid
    def list(self):
        with self.connect() as db:return [dict(r) for r in db.execute("SELECT * FROM jobs ORDER BY created")]
    def claim(self):
        with self.connect() as db:
            db.execute("BEGIN IMMEDIATE")
            db.execute("UPDATE jobs SET status=CASE WHEN attempts<3 THEN 'retry_wait' ELSE 'failed' END,"
                       "checkpoint='interrupted',error='Interrupted before finishing' WHERE status='running' AND updated<?",
                       (time.time()-LEASE_SECONDS,))
            row=db.execute("SELECT * FROM jobs WHERE status IN ('queued','retry_wait') AND attempts<3 ORDER BY created LIMIT 1").fetchone()
            if not row:return None
            now=time.time()
            db.execute("UPDATE jobs SET status='running',attempts=attempts+1,checkpoint='render_started',updated=? WHERE id=?",(now,row["id"]))
            return dict(db.execute("SELECT * FROM jobs WHERE id=?",(row["id"],)).fetchone())
    def finish(self,jid,success,error=""):
        with self.connect() as db:
            row=db.execute("SELECT attempts FROM jobs WHERE id=?",(jid,)).fetchone()
            if not row:raise WorkerError("Unknown job id.")
            status="complete" if success else ("failed" if row["attempts"]>=3 else "retry_wait")
            changed=db.execute("UPDATE jobs SET status=?,checkpoint=?,error=?,updated=? WHERE id=? AND status='running'",
                       (status,"rendered" if success else "render_failed",error,time.time(),jid)).rowcount
            if changed!=1: raise WorkerError("Job is not running; refusing invalid state transition.")
    def run_one(self):
        job=self.claim()
        if not job:return {"status":"idle","message":"No queued jobs."}
        try:
            result=render(Path(job["manifest"]),Path(job["output"]))
            self.finish(job["id"],True)
            return {"job_id":job["id"],"status":"complete","result":result}
        except Exception as e:
            self.finish(job["id"],False,str(e))
            return {"job_id":job["id"],"status":"failed_attempt","error":str(e)}
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--db",default="marceline-jobs.sqlite");sub=p.add_subparsers(dest="cmd",required=True)
    en=sub.add_parser("enqueue");en.add_argument("manifest",type=Path);en.add_argument("output",type=Path)
    sub.add_parser("run-once");sub.add_parser("list")
    a=p.parse_args();q=JobQueue(Path(a.db))
    if a.cmd=="enqueue":print(json.dumps({"job_id":q.enqueue(a.manifest,a.output),"status":"queued"}))
    elif a.cmd=="run-once":print(json.dumps(q.run_one(),indent=2))
    else:print(json.dumps(q.list(),indent=2))
if __name__=="__main__":main()
