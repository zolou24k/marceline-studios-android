#!/usr/bin/env python3
"""Ask a model behind a LiteLLM proxy for a video idea. Run on the machine where LiteLLM runs.

    pip install requests 'litellm[proxy]'
    litellm --config tools/litellm.yaml        # serves http://localhost:4000
    python3 tools/video_idea.py "a robot who finds a map"
"""
import os
import sys

import requests

API_URL = os.environ.get("LITELLM_URL", "http://localhost:4000/v1/chat/completions")
MODEL = os.environ.get("LITELLM_MODEL", "local-free")


def get_video_idea(api_url, model_name, prompt):
    headers = {"Content-Type": "application/json"}
    key = os.environ.get("LITELLM_KEY")  # never write keys into this file
    if key:
        headers["Authorization"] = "Bearer " + key
    data = {"model": model_name, "messages": [{"role": "user", "content": prompt}]}
    response = requests.post(api_url, json=data, headers=headers, timeout=120)
    if not response.ok:
        raise RuntimeError(f"HTTP {response.status_code}: {response.text[:300]}")
    return response.json()["choices"][0]["message"]["content"]


if __name__ == "__main__":
    topic = " ".join(sys.argv[1:]) or "Give me a cool YouTube video idea!"
    try:
        print(get_video_idea(API_URL, MODEL, topic))
    except (requests.RequestException, RuntimeError, KeyError, ValueError) as error:
        sys.exit(f"Could not get an idea: {error}")
