"""CPU smoke test: model initializes, trains one batch, and generates bytes."""
import torch

from model import FennGPT, VOCAB_SIZE


def main():
    torch.manual_seed(7)
    model = FennGPT(width=32, layers=2, heads=4, context=32, dropout=0.0)
    x = torch.randint(0, VOCAB_SIZE, (2, 16))
    y = torch.randint(0, VOCAB_SIZE, (2, 16))
    logits, loss = model(x, y)
    assert logits.shape == (2, 16, VOCAB_SIZE)
    assert loss is not None and torch.isfinite(loss)
    loss.backward()
    with torch.inference_mode():
        generated = model.generate(x[:1, :8], max_new_tokens=3, top_k=5)
    assert generated.shape == (1, 11)
    print("Fenn model smoke test passed.")


if __name__ == "__main__":
    main()
