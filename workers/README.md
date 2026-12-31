# Marceline local rendering worker MVP

This worker implements a first runnable production segment: an ordered shot manifest plus **user-supplied still image assets** can be assembled into an H.264 MP4 using FFmpeg.

## Run

Requires Python 3.10+ plus FFmpeg and FFprobe installed on the worker host (FFprobe is normally bundled with FFmpeg).

Create `project.json` beside the referenced images:

```json
{
  "width": 1280,
  "height": 720,
  "fps": 24,
  "shots": [
    {"image": "assets/intro.png", "duration_seconds": 3},
    {"image": "assets/scene-02.png", "duration_seconds": 5}
  ]
}
```

Then run:

```sh
python3 workers/local_manifest_renderer.py project.json output/final.mp4
```

The worker reports output size, SHA-256, shot count, and honest pipeline status. After rendering, FFprobe validates that the file can be parsed, has a video stream, plausible dimensions, a positive duration, and a plausible size. QC reports stream counts, codec, dimensions, duration, and size; it is technical media validation, not editorial/creator quality review. The generated video uses stills as a slideshow; it is not full AI text-to-video, animated character generation, voiceover, music, captioning, story continuity analysis, or platform-ready editorial QC.

## Safety and current limits

- No external AI/model API is invoked.
- No paid service, cloud secret, social account, upload, or publish action is used.
- Manifest paths must resolve to existing local files.
- FFmpeg is invoked as a subprocess with argument arrays (not shell command interpolation).
- This is a local worker prototype. Supabase job leasing/dispatch, Android background worker integration, remote storage, full media QC, and real generation providers remain separate milestones.
- The Android app does not yet automatically invoke this host worker. CI tests worker validation and source contracts; physical Android and real render tests are still needed.


## Durable local render-job queue

A separate SQLite-backed host queue persists render tasks, claims queued tasks, runs the manifest renderer, records completion checkpoints, and retries failures up to three attempts. Caller-supplied job IDs are idempotent and SQLite survives process restarts.

Commands: `python3 workers/local_job_runner.py --db ./studio-jobs.sqlite enqueue project.json output/final.mp4`; `python3 workers/local_job_runner.py --db ./studio-jobs.sqlite run-once`; `python3 workers/local_job_runner.py --db ./studio-jobs.sqlite list`.

This is an executable local worker prototype, not a Supabase-connected always-on service or Android background worker. It requires a host with Python, FFmpeg/FFprobe, and source images. AI research, script generation, provider video generation, voice/caption production, cloud capsule storage, and publishing are not included.
