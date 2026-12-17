"""Minimal private HTTP inference server for a locally trained FennGPT."""
from __future__ import annotations

import json
import os
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import torch

from model import FennGPT


CHECKPOINT = Path(os.environ.get("FENN_CHECKPOINT", "checkpoints/fenn-v2.pt"))
HOST = os.environ.get("FENN_HOST", "127.0.0.1")
PORT = int(os.environ.get("FENN_PORT", "8787"))
TOKEN = os.environ.get("FENN_INFERENCE_TOKEN", "")

if not CHECKPOINT.is_file():
    raise SystemExit(
        f"Missing {CHECKPOINT}. Train Fenn first with: "
        "python train.py --data data/train.txt"
    )

device = "cuda" if torch.cuda.is_available() else "cpu"
saved = torch.load(CHECKPOINT, map_location=device, weights_only=True)
cfg = saved["config"]
model = FennGPT(
    width=cfg["width"], layers=cfg["layers"], heads=cfg["heads"],
    context=cfg["context"], dropout=0.0,
).to(device)
model.load_state_dict(saved["state_dict"])
model.eval()


def render_messages(messages) -> str:
    lines = []
    for item in messages[-16:]:
        role = str(item.get("role", "user")).upper()
        content = str(item.get("content", ""))[:6000]
        lines.append(f"{role}: {content}")
    lines.append("ASSISTANT:")
    return "\n".join(lines)


class Handler(BaseHTTPRequestHandler):
    server_version = "FennCore/0.1"

    def send_json(self, status, payload):
        raw = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        if self.path == "/health":
            self.send_json(200, {
                "ok": True,
                "model": "Fenn v2",
                "checkpoint": CHECKPOINT.name,
                "device": device,
                "trained_from_scratch": bool(
                    saved.get("training", {}).get("initialized_from_scratch")
                ),
            })
        else:
            self.send_json(404, {"error": "Not found"})

    def do_POST(self):
        if self.path != "/v1/chat/completions":
            return self.send_json(404, {"error": "Not found"})
        if not TOKEN or self.headers.get("Authorization") != f"Bearer {TOKEN}":
            return self.send_json(401, {"error": "Unauthorized"})
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length < 2 or length > 100_000:
                return self.send_json(413, {"error": "Invalid request size"})
            body = json.loads(self.rfile.read(length))
            messages = body.get("messages")
            if not isinstance(messages, list) or not messages:
                return self.send_json(400, {"error": "messages is required"})
            prompt = render_messages(messages)
            prompt_ids = list(prompt.encode("utf-8"))
            tokens = torch.tensor([prompt_ids[-cfg["context"]:]],
                                  dtype=torch.long, device=device)
            max_new = min(max(int(body.get("max_tokens", 160)), 1), 256)
            started = time.time()
            with torch.inference_mode():
                generated = model.generate(tokens, max_new_tokens=max_new)
            new_ids = generated[0, tokens.shape[1]:].tolist()
            answer = bytes(i for i in new_ids if 0 <= i < 256).decode(
                "utf-8", errors="replace"
            ).strip()
            self.send_json(200, {
                "id": "fenn-" + str(int(started * 1000)),
                "object": "chat.completion",
                "created": int(started),
                "model": "Fenn v2",
                "choices": [{
                    "index": 0,
                    "message": {"role": "assistant", "content": answer},
                    "finish_reason": "stop",
                }],
                "usage": {
                    "prompt_tokens": len(prompt_ids),
                    "completion_tokens": len(new_ids),
                    "total_tokens": len(prompt_ids) + len(new_ids),
                },
            })
        except (ValueError, TypeError, json.JSONDecodeError):
            self.send_json(400, {"error": "Malformed request"})
        except Exception:
            self.send_json(500, {"error": "Fenn inference failed"})

    def log_message(self, fmt, *args):
        print("Fenn server:", fmt % args)


if __name__ == "__main__":
    print(f"Fenn v2 inference listening on {HOST}:{PORT} ({device})")
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
