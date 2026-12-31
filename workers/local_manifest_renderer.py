#!/usr/bin/env python3
"""Marceline local worker MVP: manifest + supplied stills -> MP4 using FFmpeg.
No cloud AI calls, paid APIs, social publishing, or secret handling in this worker.
"""
from __future__ import annotations
import argparse, hashlib, json, os, shutil, subprocess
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

def validate_output(path: Path, ffprobe: str="ffprobe", expected_duration: float|None=None) -> dict:
    """Check that rendered media has a readable video stream and plausible metadata."""
    if shutil.which(ffprobe) is None:
        raise WorkerError("FFprobe not found; install it alongside FFmpeg for media QC.")
    cmd=[ffprobe,"-v","error","-show_entries","format=duration,size:stream=codec_type,codec_name,width,height","-of","json",str(path)]
    result=subprocess.run(cmd,capture_output=True,text=True,timeout=60)
    if result.returncode: raise WorkerError("FFprobe could not read output: "+result.stderr[-1000:])
    try: data=json.loads(result.stdout)
    except json.JSONDecodeError as e: raise WorkerError("FFprobe returned invalid metadata.") from e
    streams=data.get("streams",[])
    video=[s for s in streams if s.get("codec_type")=="video"]
    if not video: raise WorkerError("QC failed: output has no video stream.")
    fmt=data.get("format",{})
    try: duration=float(fmt.get("duration",0));size=int(fmt.get("size",0))
    except (TypeError,ValueError): raise WorkerError("QC failed: invalid duration or size metadata.")
    if duration<=0 or size<1024: raise WorkerError("QC failed: duration or file size is invalid.")
    if expected_duration is not None and abs(duration-expected_duration)>0.25:
        raise WorkerError(f"QC failed: duration {duration:.2f}s does not match planned {expected_duration:.2f}s.")
    first=video[0]
    if int(first.get("width",0))<64 or int(first.get("height",0))<64:
        raise WorkerError("QC failed: video dimensions are implausibly small.")
    return {"status":"passed","duration_seconds":round(duration,3),"bytes":size,
            "video_codec":first.get("codec_name","unknown"),"width":first.get("width"),
            "height":first.get("height"),"video_streams":len(video),
            "audio_streams":sum(1 for s in streams if s.get("codec_type")=="audio")}

def render(manifest_path: Path, output_path: Path, ffmpeg: str="ffmpeg") -> dict:
    manifest=load_manifest(manifest_path);base=manifest_path.resolve().parent
    for shot in manifest["shots"]:
        p=(base/shot["image"]).resolve()
        if not p.is_file():raise WorkerError(f"Missing shot image: {shot['image']}")
        if not p.is_relative_to(base):
            raise WorkerError(f"Shot image path escapes manifest directory: {shot['image']}")
        shot["_resolved"]=str(p)
    if shutil.which(ffmpeg) is None:raise WorkerError("FFmpeg not found; install it on the worker host.")
    if output_path.resolve().is_relative_to(base):
        raise WorkerError("Output path must be outside the manifest asset directory.")
    output_path.parent.mkdir(parents=True,exist_ok=True)
    width=int(manifest.get("width",1280));height=int(manifest.get("height",720));fps=int(manifest.get("fps",24))
    if width<64 or height<64 or width>3840 or height>2160 or fps<1 or fps>60:
        raise WorkerError("Output dimensions or FPS outside supported safe bounds.")
    # One looped input per shot gives each still an exact length; the concat demuxer did not.
    cmd=[ffmpeg,"-hide_banner","-loglevel","error","-y"]
    filters=[];total=0.0
    for i,shot in enumerate(manifest["shots"]):
        frames=max(1,round(float(shot["duration_seconds"])*fps));total+=frames/fps
        cmd+=["-loop","1","-framerate",str(fps),"-i",shot["_resolved"]]
        filters.append(f"[{i}:v]trim=end_frame={frames},setpts=PTS-STARTPTS,"
                       f"scale={width}:{height}:force_original_aspect_ratio=decrease,"
                       f"pad={width}:{height}:(ow-iw)/2:(oh-ih)/2,setsar=1,format=yuv420p[v{i}]")
    count=len(manifest["shots"])
    filters.append("".join(f"[v{i}]" for i in range(count))+f"concat=n={count}:v=1:a=0[out]")
    cmd+=["-filter_complex",";".join(filters),"-map","[out]","-r",str(fps),
          "-c:v","libx264","-pix_fmt","yuv420p","-movflags","+faststart",str(output_path)]
    output_path.parent.mkdir(parents=True,exist_ok=True)
    result=subprocess.run(cmd,capture_output=True,text=True,timeout=900)
    if result.returncode:raise WorkerError("FFmpeg render failed: "+result.stderr[-1200:])
    if not output_path.is_file() or output_path.stat().st_size<1024:raise WorkerError("Render output missing or implausibly small.")
    qc=validate_output(output_path,expected_duration=total)
    return {"status":"rendered","output":str(output_path),"bytes":output_path.stat().st_size,
            "sha256":sha256_file(output_path),"shot_count":len(manifest["shots"]),
            "source":"provided_still_assets","provider_generation":"not_connected","qc":qc}

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("manifest",type=Path);p.add_argument("output",type=Path);p.add_argument("--ffmpeg",default="ffmpeg");args=p.parse_args()
    try:print(json.dumps(render(args.manifest,args.output,args.ffmpeg),indent=2))
    except (WorkerError,ValueError,KeyError,OSError,subprocess.TimeoutExpired) as e:
        p.exit(2,f"Marceline worker error: {e}\n")
if __name__=="__main__":main()
