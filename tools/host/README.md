# Host desk tool (`cyberguard` Python package)

PC-side tool for Phase 1: read the ESP32 over USB serial, record captures, replay fixtures, and try
the rule + LLM-router logic before the Android app has a transport. **Not shipped to phones.**
The canonical phone logic is Kotlin in `android/core`; both must pass `protocol/fixtures/expected.json`.

## WSL (tests, replay, LLM experiments)
    cd tools/host
    python3 -m venv .venv-wsl && . .venv-wsl/bin/activate
    pip install -e ".[dev]"
    pytest -q
    python -m cyberguard --simulate --no-llm
    python -m cyberguard --replay ../../protocol/fixtures/deauth_while_hopping.ndjson --no-llm

## Windows (real ESP32 on a COM port)
    cd tools\host
    py -m venv .venv-win ; .venv-win\Scripts\activate
    pip install -e ".[dev]"
    python -m cyberguard --serial COM5 --log ..\..\lab\recordings\home-baseline.ndjson

## LLM router (optional)
Both backends speak the OpenAI-compatible chat API.
- Local: `CG_LOCAL_URL` (default `http://127.0.0.1:8080/v1`, llama.cpp `llama-server`; Ollama is `http://127.0.0.1:11434/v1`), `CG_LOCAL_MODEL`.
- Cloud: `CG_CLOUD_URL`, `CG_CLOUD_MODEL`, `CG_CLOUD_KEY` — set in your shell, never in files.
Without either, explanations fall back to built-in templates (offline path must always work).
