"""Train FennGPT from random initialization on a local text corpus."""
from __future__ import annotations

import argparse
import json
import random
from pathlib import Path

import torch

from model import FennGPT, VOCAB_SIZE


def encode(text: str) -> list[int]:
    return list(text.encode("utf-8")) + [256]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", default="data/train.txt")
    parser.add_argument("--out", default="checkpoints/fenn-v2.pt")
    parser.add_argument("--steps", type=int, default=3000)
    parser.add_argument("--batch-size", type=int, default=16)
    parser.add_argument("--context", type=int, default=256)
    parser.add_argument("--width", type=int, default=128)
    parser.add_argument("--layers", type=int, default=4)
    parser.add_argument("--heads", type=int, default=4)
    parser.add_argument("--lr", type=float, default=3e-4)
    args = parser.parse_args()

    source = Path(args.data)
    if not source.is_file():
        raise SystemExit(
            f"Training data not found: {source}. Create a licensed, curated "
            "UTF-8 corpus at this path first. No data is downloaded."
        )

    text = source.read_text(encoding="utf-8")
    ids = torch.tensor(encode(text), dtype=torch.long)
    if len(ids) < args.context + 2:
        raise SystemExit("Training corpus is too small for the selected context.")

    random.seed(42)
    torch.manual_seed(42)
    device = "cuda" if torch.cuda.is_available() else "cpu"
    model = FennGPT(args.width, args.layers, args.heads, args.context).to(device)
    optimizer = torch.optim.AdamW(model.parameters(), lr=args.lr)
    data = ids.to(device)

    print(f"Training Fenn from random initialization on {device}.")
    print(f"Parameters: {sum(p.numel() for p in model.parameters()):,}")
    print(f"Corpus bytes/tokens: {len(ids):,}")

    model.train()
    for step in range(1, args.steps + 1):
        starts = torch.randint(0, len(data) - args.context - 1,
                               (args.batch_size,), device=device)
        x = torch.stack([data[i:i + args.context] for i in starts])
        y = torch.stack([data[i + 1:i + args.context + 1] for i in starts])
        _, loss = model(x, y)
        optimizer.zero_grad(set_to_none=True)
        loss.backward()
        torch.nn.utils.clip_grad_norm_(model.parameters(), 1.0)
        optimizer.step()
        if step == 1 or step % 100 == 0:
            print(f"step {step}/{args.steps} loss={loss.item():.4f}")

    output = Path(args.out)
    output.parent.mkdir(parents=True, exist_ok=True)
    checkpoint = {
        "state_dict": model.cpu().state_dict(),
        "config": {
            "width": args.width,
            "layers": args.layers,
            "heads": args.heads,
            "context": args.context,
            "vocab_size": VOCAB_SIZE,
        },
        "training": {
            "steps": args.steps,
            "corpus_tokens": len(ids),
            "initialized_from_scratch": True,
        },
    }
    torch.save(checkpoint, output)
    output.with_suffix(".json").write_text(
        json.dumps(checkpoint["config"], indent=2), encoding="utf-8"
    )
    print(f"Saved checkpoint: {output}")


if __name__ == "__main__":
    main()
