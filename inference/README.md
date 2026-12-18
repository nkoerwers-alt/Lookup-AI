# Fenn v2 inference — NVIDIA NIM

Fenn's chat backend currently uses NVIDIA's hosted NIM API for model inference.
Cloudflare Workers handle authentication, routing, usage limits, and app logic.
Cloudflare D1 stores accounts, conversations, memories, and usage only.

## Provider configuration

The Worker calls:

`POST https://integrate.api.nvidia.com/v1/chat/completions`

It authenticates using the `NVIDIA_API_KEY` Worker secret. The default model
is `meta/llama-3.1-8b-instruct`; set the optional `NVIDIA_MODEL` Worker
variable to another model currently enabled for the NVIDIA API key.

NVIDIA documents this OpenAI-compatible chat-completions endpoint and Bearer
authentication in its API reference:
https://docs.api.nvidia.com/nim/reference/llm-apis

## Configure the secret

If `NVIDIA_API_KEY` is already present in the Worker secrets, no key needs to
be copied into source code. Otherwise add it as a Worker secret using the
Cloudflare dashboard or Wrangler:

```powershell
npx wrangler secret put NVIDIA_API_KEY
```

Never commit the key or put it in `wrangler.toml`.

## Health and troubleshooting

The Worker `/health` endpoint reports whether the NVIDIA secret is configured;
it does not make a paid inference request. A chat request is the actual
inference test. NVIDIA may reject a request if the key lacks access to the
selected model or hosted inference endpoints, or if the model identifier is
not available to the account.

The original from-scratch Fenn model experiment remains in `fenn-core/`,
but it is not the active chat inference path while NVIDIA NIM is enabled.
