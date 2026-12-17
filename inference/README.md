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

The Worker expects these settings:

- `FENN_INFERENCE_URL`: HTTPS base URL of the private model hostname (no trailing slash).
- `FENN_MODEL_NAME`: actual Ollama model tag, for example `qwen2.5:3b`. If omitted, the Worker uses `qwen2.5:3b`.
- `FENN_ACCESS_CLIENT_ID` and `FENN_ACCESS_CLIENT_SECRET`: Cloudflare Access service-token credentials for the protected hostname.

The Worker sends the Access credentials as headers and calls the OpenAI-compatible `POST /v1/chat/completions` route. Fenn's public identity remains **Fenn v2**; the local model tag is an implementation detail.

Do not set it to `localhost`: localhost inside a Cloudflare Worker is not your laptop.

### Secure connection checklist

1. Install `cloudflared` on the Windows machine running Ollama.
2. In a Cloudflare account, create a named Tunnel and route a hostname on a domain you control and have added to Cloudflare to `http://localhost:11434`.
3. Create a Cloudflare Access self-hosted application for that hostname. Set its policy to **Service Auth** and create a service token.
4. Add the following Worker secrets (never put the values in GitHub or the Android app):

   ```powershell
   npx wrangler secret put FENN_INFERENCE_URL
   npx wrangler secret put FENN_ACCESS_CLIENT_ID
   npx wrangler secret put FENN_ACCESS_CLIENT_SECRET
   ```

5. If you use a different Ollama model tag, set the Worker variable `FENN_MODEL_NAME` to that exact tag (default: `qwen2.5:3b`).
6. Keep Ollama and the named Tunnel running whenever Fenn chat should work.

Do not expose Ollama's port 11434 directly to the public internet. Keep the Access credentials only in Worker secrets; these are infrastructure credentials, not model-provider API keys.

The Worker code is prepared to call that endpoint, but it is intentionally not deployed until the inference host and secure tunnel exist. Otherwise chat would be unavailable.

## Hardware limits

A 16 GB RAM laptop can test a small quantized model, but responses may be slow and it is not a reliable 24/7 public server. A public release needs an always-on machine with enough RAM/VRAM for the chosen model and expected traffic.
