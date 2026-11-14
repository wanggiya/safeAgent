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
    python -m cyberguard --serial COM5 --log ..\..\lab\recordings\home-baseline.ndjson --no-llm

## F1 finite raw capture and schema validation (Windows)

The `dev` extra pins pytest 8.4.2, pyserial 3.5 and jsonschema 4.25.1. jsonschema is used only by the
offline validation CLI, not by the runtime rule/replay pipeline. See firmware/esp32s3/requirements-dev.txt
for the separately pinned PlatformIO build CLI. Run from the repository root with the Windows venv:

    tools/host/.venv-win/Scripts/python.exe -m cyberguard.capture --serial COM5 --seconds 3605 --log lab/recordings/f1-soak-01.ndjson --report lab/results/f1/soak-capture-01.json
    tools/host/.venv-win/Scripts/python.exe -m cyberguard.validate lab/recordings/f1-soak-01.ndjson --hardware --min-seconds 3600 --report lab/results/f1/soak-validation-01.json

Create lab/results/f1 first. Use an unused filename; capture never overwrites a recording. The capture
sends one fixed `ping`, preserves raw serial bytes, stops after the requested duration and fails on
serial errors or a 64 MiB size cap. No models/network calls. It enforces ignored lab/recordings storage.
On Windows it requests a 64 KiB receive buffer. At duration expiry it finishes the current line with
at most two seconds' grace. Optional `--stop-file lab/results/f1/stop` allows a graceful early stop
when that local file appears; interruption is recorded as failure. Remove/use a different stop-file
path before starting another recording. Forced process termination can leave a partial final line.

Validator uses protocol/event.schema.json, strict UTF-8 and JSON, bounded 8192-byte lines and aggregate
state. It reports invalid-line counts/reason codes without echoing external data. `--hardware` adds
ESP32-source, sequence continuity, monotonic timestamps, required F1 event kinds and a heap gate.
After 60 s warmup: at least two heap samples, <=4096-byte endpoint loss, <=8192-byte range. This is a
predeclared bounded-soak criterion, not proof of no leak. `--min-seconds` measures sensor uptime span;
an empty/short file cannot pass the one-hour gate. Exit 0 means pass, 1 validation failure, 2 setup error.

Fixtures containing intentional bad rows are expected to fail strict whole-file validation. In
particular quiet_baseline.ndjson includes three deliberate malformed rows; do not remove them to
make validation pass. Rule tests must continue to ignore/reject them and keep expected findings.
Real F1 results and limitations are recorded in docs/status/F1_SENSOR_VALIDATION.md.

## LLM router (optional)
Both backends speak the OpenAI-compatible chat API.
- Local: `CG_LOCAL_URL` (default `http://127.0.0.1:8080/v1`, llama.cpp `llama-server`; Ollama is `http://127.0.0.1:11434/v1`), `CG_LOCAL_MODEL`.
- Cloud: `CG_CLOUD_URL`, `CG_CLOUD_MODEL`, `CG_CLOUD_KEY` — set in your shell, never in files.
Without either, explanations fall back to built-in templates (offline path must always work).
