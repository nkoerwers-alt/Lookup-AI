# Fenn v2 Core — original model prototype

This directory contains an original decoder-only Transformer implementation.
It starts with randomly initialized parameters and trains only on a corpus that
Vibe supplies locally. It does not download model weights or call a model
provider. PyTorch is the numerical computing framework; it is not a model
provider.

## What this is — and is not

- The architecture, byte tokenizer, training loop, and inference HTTP server
  are implemented in this repository.
- The model begins untrained. A checkpoint does not exist until training runs.
- The starter configuration is intentionally tiny and is a research prototype,
  not ChatGPT-level intelligence.
- The current implementation is byte-level and does not yet include instruction
  tuning, preference training, retrieval, tool use, or a production tokenizer.
- Cloudflare D1 remains application storage only. It does not run inference.

## Requirements

Python 3.11+ and PyTorch. On Windows, create a virtual environment:

```powershell
cd fenn-core
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install --upgrade pip
pip install -r requirements.txt
```

## Prepare training data

Create `data/train.txt` yourself using text that Vibe has permission to use.
The trainer does not fetch or silently import any corpus. Keep private data,
credentials, personal conversations, and copyrighted books or datasets without
appropriate rights out of the training corpus.

## Train from random initialization

```powershell
python train.py --data data/train.txt --steps 3000
```

This writes `checkpoints/fenn-v2.pt`. The default model is small enough to
experiment with on CPU, but CPU training can be very slow. A small corpus and a
few thousand steps produce only a learning experiment, not a capable assistant.
Real conversational quality requires a much larger curated corpus, extensive
training compute, evaluation, and additional fine-tuning stages.

## Run the private inference API

Set a long random token in the environment before starting the server:

```powershell
$env:FENN_INFERENCE_TOKEN = "replace-with-a-long-random-secret"
python server.py
```

The server binds to loopback by default (127.0.0.1:8787). Do not expose this
port directly to the public internet. Put it behind a secure, authenticated
tunnel/reverse proxy when connecting the Cloudflare Worker. Configure the
Worker's `FENN_INFERENCE_URL` to the reachable HTTPS base URL and
`FENN_INFERENCE_TOKEN` to the same secret.

## API

- `GET /health`
- `POST /v1/chat/completions` with a Bearer token and an OpenAI-compatible
  chat-completions request body. This compatibility is only an HTTP shape; it
  does not connect to or depend on OpenAI.

The API cannot answer until a trained checkpoint exists.
