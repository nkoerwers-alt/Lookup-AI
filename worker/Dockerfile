# Fenn v2 self-hosted inference container.
# The model runs inside Cloudflare Containers; no hosted inference API is used.
FROM ghcr.io/ggml-org/llama.cpp:server

EXPOSE 8080

# Small quantized open-weight model suitable for the current Cloudflare
# standard-4 container limit. The weights are downloaded into this container,
# not requested from a model inference provider.
CMD ["-hf", "ggml-org/Qwen3-1.7B-GGUF:Q4_K_M", "--host", "0.0.0.0", "--port", "8080", "--alias", "Fenn v2", "-c", "4096", "-ngl", "0"]
