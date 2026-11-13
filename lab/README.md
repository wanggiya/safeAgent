# Lab

Only test against networks and devices **you own**. Use a spare router or a phone hotspot as the target.

- `recordings/` — raw NDJSON captured with `tools/host --log`. Ignored by Git (may contain neighbours' SSIDs/MACs).
  To turn one into a shared fixture: redact SSIDs/BSSIDs, copy to `protocol/fixtures/`, add its expected
  findings to `protocol/fixtures/expected.json`, and run both Python and Kotlin fixture tests.
- `results/` — generated validation results, ignored by Git.

Creating real deauth floods requires transmitting attack frames; that is illegal on networks you don't own
in most countries and is out of scope for this repo. Use synthetic fixtures for flood cases unless you
have an isolated, owned RF test setup and understand local law.
