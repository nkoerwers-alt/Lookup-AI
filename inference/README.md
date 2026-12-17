# Fenn v2 — Cloudflare-hosted inference

Fenn inference runs as a Cloudflare Container. The Worker routes chat requests to that container, and D1 remains the persistent data store.

There is no Groq, OpenAI, Ollama, or Cloudflare Workers AI inference call.

## Architecture

- Cloudflare Worker — authentication, API, limits, and routing.
- Cloudflare Container — runs llama.cpp and serves the model over an internal HTTP endpoint.
- Cloudflare D1 — accounts, conversations, memories, and usage records.

## Model

The initial container uses ggml-org/Qwen3-1.7B-GGUF:Q4_K_M, a quantized open-weight model served inside the container. Fenn v2 is the product identity; the underlying weights are not trained from scratch by Vibe.

The container is configured as Cloudflare standard-4: 4 vCPU, 12 GiB memory, and 20 GB disk. This is CPU inference, not GPU inference. Expect modest throughput and test quality before inviting users.

## Deploy

Requirements:
- Cloudflare Workers Paid plan (Containers are not available on the Free plan).
- Wrangler 4 and Docker-compatible image build/push support.
- Existing D1 binding DB and Worker secret SESSION_SECRET.

From the worker directory:

```powershell
npm install
npx wrangler deploy
```

Wrangler builds and deploys the container image and Worker together. Then check:

```powershell
Invoke-RestMethod https://lookup-ai-backend.nkoerwers.workers.dev/health
```

A successful health response should report inferenceConfigured: true. The first chat request may take longer while the container starts and downloads the model weights.

## Important limits

Cloudflare Containers are billed separately from D1 and Worker requests. The standard-4 instance is the largest standard size documented here. This setup is a small-model prototype, not a high-throughput production model.
