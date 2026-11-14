import io
import json

import pytest

from cyberguard.validate import MAX_LINE_BYTES, SCHEMA, acceptance, validate_stream

SCHEMA_DATA = json.loads(SCHEMA.read_text(encoding="utf-8"))


@pytest.mark.parametrize("fixture", sorted((SCHEMA.parent / "fixtures").glob("*.ndjson")), ids=lambda p: p.name)
def test_existing_shared_fixtures_accept_valid_rows_and_reject_deliberate_bad_rows(fixture):
    with fixture.open("rb") as stream:
        result = validate_stream(stream, SCHEMA_DATA)
    # quiet_baseline deliberately includes malformed JSON, v=2 and a non-object data field.
    expected_invalid = 3 if fixture.name == "quiet_baseline.ndjson" else 0
    assert result["invalid"] == expected_invalid
    assert result["valid"] > 0
    assert result["basicPass"] == (expected_invalid == 0)


def row(seq=0, ts=0, kind="heartbeat", **data):
    return json.dumps(dict(v=1, seq=seq, ts=ts, src="esp32", type=kind, data=data)).encode() + b"\n"


def check(raw, hardware=True):
    return validate_stream(io.BytesIO(raw), SCHEMA_DATA, hardware=hardware)


def test_gaps_duplicates_and_clock_rollback_are_reported_separately():
    result = check(row(2, 10) + row(5, 20) + row(5, 15))
    assert (result["sequenceGaps"], result["sequenceResetsOrDuplicates"], result["timeRegressions"]) == (2, 1, 1)
    assert not result["basicPass"]


@pytest.mark.parametrize("bad", [b"not json\n", b'{}\n', b'\xff\n', b'{"ts":NaN}\n',
                                  row(ts=float("inf")), row(ts=10 ** 400)])
def test_bad_input_is_bounded_and_not_echoed(bad):
    result = check(bad + row())
    assert result["invalid"] == 1 and result["valid"] == 1
    assert set(result["errors"][0]) == {"line", "reason"}


def test_oversized_line_is_drained_once_and_next_event_is_read():
    result = check(b"x" * (MAX_LINE_BYTES * 3) + b"\n" + row())
    assert result["lines"] == 2 and result["invalid"] == 1 and result["valid"] == 1


def test_schema_valid_file_is_not_automatically_a_hardware_pass():
    result = check(row())
    assert result["basicPass"]
    assert set(acceptance(result, hardware=True, min_seconds=3600)) == {
        "duration", "missing_event_kinds", "heap_stability"}


def test_empty_file_fails():
    assert not check(b"")["basicPass"]


def test_hardware_gate_checks_event_kinds_duration_and_heap_after_warmup():
    events = [row(0, 0, "hello", fw="test", board="test"),
              row(1, 1000, "ap_seen", ssid="test", bssid="00:11:22:33:44:55", auth=0, ch=1, rssi=-50),
              row(2, 2000, "deauth_rate", per_s=0, ch=1),
              row(3, 3000, "beacon_rate", per_s=1, ch=1),
              row(4, 60_000, heap=100_000), row(5, 3_660_000, heap=99_000)]
    result = check(b"".join(events))
    assert acceptance(result, hardware=True, min_seconds=3600) == []
    assert result["steadyHeap"]["drop"] == 1000


def test_heap_loss_is_not_hidden_by_valid_json():
    result = check(row(0, 0) + row(1, 60_000, heap=100_000) + row(2, 90_000, heap=80_000))
    assert "heap_stability" in acceptance(result, hardware=True, min_seconds=0)
