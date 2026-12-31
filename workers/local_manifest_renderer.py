#!/usr/bin/env python3
"""Marceline local worker MVP: manifest + supplied stills -> MP4 using FFmpeg.
No cloud AI calls, paid APIs, social publishing, or secret handling in this worker.
"""
from __future__ import annotations
import argparse, hashlib, json, os, shutil, subprocess, tempfile
from pathlib import Path

class WorkerError(RuntimeError): pass

def load_manifest(path: Path) -> dict:
    data=json.loads(path.read_text(encoding="utf-8"))
    shots=data.get("shots")
    if not isinstance(shots,list) or not shots:
        raise WorkerError("Manifest must contain a non-empty shots list.")
    for i,shot in enumerate(shots):
        if not isinstance(shot,dict) or not shot.get("image"):
            raise WorkerError(f"Shot {i+1} needs an image asset path.")
        if float(shot.get("duration_seconds",0))<=0:
            raise WorkerError(f"Shot {i+1} duration_seconds must be positive.")
    return data

def sha256_file(path: Path) -> str:
    h=hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda:f.read(1024*1024),b""):h.update(chunk)
    return h.hexdigest()

def render(manifest_path: Path, output_path: Path, ffmpeg: str="ffmpeg") -> dict:
    manifest=load_manifest(manifest_path);base=manifest_path.resolve().parent
    for shot in manifest["shots"]:
        p=(base/shot["image"]).resolve()
        if not p.is_file():raise WorkerError(f"Missing shot image: {shot['image']}")
        shot["_resolved"]=str(p)
    if shutil.which(ffmpeg) is None:raise WorkerError("FFmpeg not found; install it on the worker host.")
    output_path.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="marceline-render-") as td:
        concat=Path(td)/"concat.txt"
        lines=[]
        for shot in manifest["shots"]:
            lines.append("file '"+shot["_resolved"].replace("'","'\\''")+"'")
            lines.append("duration "+str(float(shot["duration_seconds"])))
        lines.append("file '"+manifest["shots"][-1]["_resolved"].replace("'","'\\''")+"'")
        concat.write_text("\n".join(lines)+"\n",encoding="utf-8")
        width=int(manifest.get("width",1280));height=int(manifest.get("height",720));fps=int(manifest.get("fps",24))
        if width<64 or height<64 or width>3840 or height>2160 or fps<1 or fps>60:
            raise WorkerError("Output dimensions or FPS outside supported safe bounds.")
        cmd=[ffmpeg,"-hide_banner","-loglevel","error","-y","-f","concat","-safe","0","-i",str(concat),
             "-vf",f"scale={width}:{height}:force_original_aspect_ratio=decrease,pad={width}:{height}:(ow-iw)/2:(oh-ih)/2,format=yuv420p",
             "-r",str(fps),"-c:v","libx264","-pix_fmt","yuv420p","-movflags","+faststart",str(output_path)]
        result=subprocess.run(cmd,capture_output=True,text=True,timeout=900)
        if result.returncode:raise WorkerError("FFmpeg render failed: "+result.stderr[-1200:])
    if not output_path.is_file() or output_path.stat().st_size<1024:raise WorkerError("Render output missing or implausibly small.")
    return {"status":"rendered","output":str(output_path),"bytes":output_path.stat().st_size,
            "sha256":sha256_file(output_path),"shot_count":len(manifest["shots"]),
            "source":"provided_still_assets","provider_generation":"not_connected","qc":"basic_file_integrity_only"}

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("manifest",type=Path);p.add_argument("output",type=Path);p.add_argument("--ffmpeg",default="ffmpeg");args=p.parse_args()
    try:print(json.dumps(render(args.manifest,args.output,args.ffmpeg),indent=2))
    except (WorkerError,ValueError,KeyError,OSError,subprocess.TimeoutExpired) as e:
        p.exit(2,f"Marceline worker error: {e}\n")
if __name__=="__main__":main()
