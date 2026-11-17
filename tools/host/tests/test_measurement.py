import io
import json
from pathlib import Path

from cyberguard.validate import validate_stream

PROTOCOL = Path(__file__).resolve().parents[3] / "protocol"


def test_measured_fixture_schema_and_cross_field_consistency():
    schema = json.loads((PROTOCOL / "event.schema.json").read_text())
    raw = (PROTOCOL / "fixtures/measured_windows.ndjson").read_bytes()
    result = validate_stream(io.BytesIO(raw), schema)
    assert result["invalid"] == 0
    events = [json.loads(line) for line in raw.splitlines()]
    events[0]["data"]["per_s"] = 99
    result = validate_stream(io.BytesIO((json.dumps(events[0]) + "\n").encode()), schema)
    assert result["invalid"] == 1
    assert result["errors"][0]["reason"] == "measurement_inconsistent"
