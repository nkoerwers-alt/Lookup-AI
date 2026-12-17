# Fenn self-hosted inference (Windows)

Fenn does not use Groq, OpenAI, Cloudflare Workers AI, or another hosted model API.
The model runs on hardware controlled by Vibe. Cloudflare D1 remains the data store.

## Local development

1. Install Ollama for Windows: https://ollama.com/download
2. Open PowerShell and download/run a small model suitable for a 16 GB RAM laptop:

   ```powershell
   ollama pull qwen2.5:3b
   ollama serve
   ```

3. In a second PowerShell window, verify Ollama's OpenAI-compatible endpoint:

   ```powershell
   Invoke-RestMethod -Method Post -Uri http://localhost:11434/v1/chat/completions -ContentType "application/json" -Body (@{
     model = "qwen2.5:3b"
     messages = @(@{ role = "user"; content = "Reply with exactly OK." })
     stream = $false
   } | ConvertTo-Json -Depth 8)
   ```

This confirms inference is local. It does not expose the model to the internet.

## Connecting the deployed Cloudflare Worker

The Worker expects `FENN_INFERENCE_URL` to be the HTTPS base URL of a private, self-hosted inference endpoint that implements the OpenAI-compatible `POST /v1/chat/completions` route.

Do not set it to `localhost`: localhost inside a Cloudflare Worker is not your laptop.

For a public beta, run the model on an always-on machine and connect it through a secured Cloudflare Tunnel / Access policy. Do not expose Ollama's port 11434 directly to the public internet. Keep the Access credentials on the Worker as private secrets; these are infrastructure credentials, not model-provider API keys.

The Worker code is prepared to call that endpoint, but it is intentionally not deployed until the inference host and secure tunnel exist. Otherwise chat would be unavailable.

## Hardware limits

A 16 GB RAM laptop can test a small quantized model, but responses may be slow and it is not a reliable 24/7 public server. A public release needs an always-on machine with enough RAM/VRAM for the chosen model and expected traffic.
