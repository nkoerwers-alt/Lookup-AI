# Fenn self-hosted AI

This folder is the GPU-host deployment starter for Fenn. The Cloudflare Worker calls an OpenAI-compatible endpoint hosted by this server. D1 remains the source of truth for users, conversations and memories.

## Architecture

- Android app -> existing Cloudflare Worker
- Worker -> private Cloudflare Tunnel -> vLLM server
- Worker -> existing D1 binding `DB`
- vLLM serves the model; it does not store Fenn user data

The Worker expects `FENN_AI_BASE_URL` to be the HTTPS base URL ending in `/v1`, for example `https://inference.example.com/v1`. It appends `/chat/completions` itself. `FENN_AI_MODEL` must match the served model name (default `fenn-local`).

## GPU host requirements

This starter targets a Linux server with an NVIDIA CUDA-compatible GPU, working NVIDIA drivers and the NVIDIA Container Toolkit. It is not suitable for a CPU-only machine or an AMD GPU as written. GPU VRAM, system RAM, disk space and model license must be checked before choosing `MODEL_ID`; do not assume every model fits.

## Prepare the host

1. Install Docker Engine and the Docker Compose plugin.
2. Install the NVIDIA driver and NVIDIA Container Toolkit, then verify Docker can see the GPU with `docker run --rm --gpus all nvidia/cuda:12.4.1-base-ubuntu22.04 nvidia-smi`.
3. Copy `.env.example` to `.env` and fill in a model ID that fits the actual GPU and whose license permits this use.
4. Generate a long random `FENN_AI_SERVER_TOKEN`. Keep it private.
5. Create a Cloudflare Tunnel in the Cloudflare dashboard. Configure a public hostname such as `inference.example.com` with service `http://vllm:8000`. Use the tunnel token in `CLOUDFLARE_TUNNEL_TOKEN`.
6. Start the server with `docker compose up -d` and inspect startup with `docker compose logs -f vllm`.

The model port is only exposed inside the private Docker network; it is not published directly to the internet. Cloudflare Tunnel provides HTTPS at the hostname. Keep the inference token secret.

## Configure the Worker

In the `worker/` directory, set the following Worker variables (the base URL ends in `/v1`):

- `FENN_AI_BASE_URL=https://inference.example.com/v1`
- `FENN_AI_MODEL=fenn-local`

Set the matching secret:

```sh
npx wrangler secret put FENN_AI_SERVER_TOKEN
```

Keep the existing `SESSION_SECRET`, Google configuration, D1 binding, Exa configuration and other existing secrets. Do not delete or recreate the D1 database.

Deploy the Worker only after the GPU server and tunnel are reachable. The `/health` endpoint reports missing configuration without exposing secret values.

## Important operational notes

- The Worker sends the existing chat and memory-extraction prompts to the self-hosted model using the OpenAI chat-completions format.
- This change removes the Groq dependency from the Worker code. It does not magically provision a GPU host; the server must be deployed and configured first.
- This starter does not select a model or promise zero-cost hosting. GPU capacity and hosting availability depend on the machine/provider.
- Pin a tested vLLM image version before production; `latest` is used here only for initial bring-up.
- Test normal chat, guest chat, Google sign-in, memory extraction, Fenn Web, long prompts, timeouts and concurrent requests before production cutover.
- Do not point the production Worker at an untested server. Keep this work on the feature branch until end-to-end testing passes.
