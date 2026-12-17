# Fenn v2 — original model development

Fenn's model implementation is in `fenn-core/`. It is a decoder-only
Transformer initialized from random weights and trained only on a corpus that
Vibe supplies. No pretrained model weights, model provider, Ollama, Groq,
OpenAI, Cloudflare Workers AI, or Cloudflare Containers are used.

## Architecture

- Android app — client UI.
- Cloudflare Worker — authentication, API, usage limits, and routing.
- Vibe-controlled machine — runs the original Fenn inference server.
- Cloudflare D1 — accounts, conversations, memories, and usage only.

## Model status

The repository now contains the architecture, byte-level tokenizer, training
loop, and authenticated inference server. **This does not mean a capable model
has already been trained.** A checkpoint must be created by running the
training process on licensed training data. The starter model is intentionally
small and is not comparable to ChatGPT. The current laptop can be used for
experiments, but CPU training will be slow and the resulting model will have
limited ability.

See [fenn-core/README.md](../fenn-core/README.md) for setup, training, and
inference instructions.

## Connect the Worker after training

The inference server listens on loopback by default at port 8787. It requires
a trained checkpoint and a long random bearer token. Do not expose the port
directly to the public internet.

After placing the server behind a secure HTTPS tunnel or reverse proxy, set
these Worker settings:

- `FENN_INFERENCE_URL`: HTTPS base URL for Vibe's server (no path suffix).
- `FENN_INFERENCE_TOKEN`: same secret configured on the inference server.

The Worker appends `/v1/chat/completions` and sends the token as a Bearer
credential. This is Vibe's own server; the OpenAI-compatible route shape is
only a wire format and does not call OpenAI.

The Worker and D1 remain independently usable for authentication and storage
while inference is not connected. Chat correctly returns HTTP 503 until the
trained model server is configured.

## Deployment

Deploy the Worker from the `worker/` directory after reviewing its settings:

```powershell
npm install
npx wrangler deploy
```

Deployment does not train the model or create the inference server. Those are
separate steps and must be completed and tested before chat can work.
