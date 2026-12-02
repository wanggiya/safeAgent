import json
from pathlib import Path

import pytest

from cyberguard.events import Event
from cyberguard.agents import Orchestrator
from cyberguard.rules import DeauthFloodRule, EvilTwinRule, RadioRules

PROTOCOL = Path(__file__).resolve().parents[3] / "protocol"
CASES = json.loads((PROTOCOL / "decoder-cases.json").read_text())
TRACES = json.loads((PROTOCOL / "radio-rule-cases.json").read_text())


@pytest.mark.parametrize("case", CASES, ids=lambda c: c["name"])
def test_shared_decoder_contract(case):
    assert (Event.from_json(case["line"]) is not None) == case["accepted"]
    assert (Event.from_json(case["line"].encode()) is not None) == case["accepted"]


@pytest.mark.parametrize("case", TRACES, ids=lambda c: c["name"])
def test_shared_rule_traces(case):
    rules = RadioRules()
    assert [[f.kind for f in rules.feed_line(line)] for line in case["lines"]] == case["expected"]
    orchestrator = Orchestrator(None)
    assert [[r["finding"].kind for r in orchestrator.handle_line(line)] for line in case["lines"]] == case["expected"]


def ap(ts, id, auth, ssid="test"):
    return Event(ts, "sim", "ap_seen", dict(ssid=ssid, bssid=f"00:11:22:33:00:{id:02x}", auth=auth))


def test_both_memory_limits_keep_existing_peer_updates():
    rule = EvilTwinRule(max_ssids=1, max_aps_per_ssid=2)
    assert rule.feed(ap(0, 1, 3)) is None
    assert rule.feed(ap(1, 2, 3)) is None
    assert rule.feed(ap(2, 3, 0)) is None
    assert rule.feed(ap(3, 4, 0, "other")) is None
    finding = rule.feed(ap(4, 2, 0))
    assert finding.kind == "evil_twin" and len(finding.evidence["aps"]) == 2
    rule.feed(ap(5, 2, 3))
    assert finding.evidence["aps"]["00:11:22:33:00:02"] == 0
    assert len(rule.seen) == len(rule.alerted) == 1


def test_deauth_channel_state_is_bounded_even_for_direct_bad_events():
    rule = DeauthFloodRule()
    for channel in range(1000):
        rule.feed(Event(channel, "sim", "deauth_rate", dict(ch=channel, per_s=20)))
    assert len(rule.recent) == 196


def test_invalid_utf8_and_nonfinite_direct_numbers_do_not_crash():
    assert Event.from_json(b"\xff") is None
    assert DeauthFloodRule().feed(Event(0, "sim", "deauth_rate", dict(ch=6, per_s=float("inf")))) is None


def test_explicit_reset_starts_a_fresh_baseline():
    rules = RadioRules()
    event = Event(1000, "sim", "beacon_rate", dict(ch=1, per_s=200))
    assert len(rules.feed(event)) == 1
    assert rules.feed(event) == []
    rules.reset()
    assert len(rules.feed(event)) == 1


@pytest.mark.parametrize("patch", [dict(ts="bad"), dict(ts=True), dict(ts=float("inf")),
                                  dict(seq="bad"), dict(seq=True), dict(seq=-1)])
def test_direct_python_event_cannot_crash_or_bridge_evidence(patch):
    rules = RadioRules()
    rules.feed(Event(0, "sim", "deauth_rate", dict(ch=6, per_s=10)))
    rules.feed(Event(1, "sim", "deauth_rate", dict(ch=6, per_s=10)))
    bad = Event(2, "sim", "deauth_rate", dict(ch=6, per_s=10))
    for key, value in patch.items(): setattr(bad, key, value)
    assert rules.feed(bad) == []
    assert rules.feed(Event(3, "sim", "deauth_rate", dict(ch=6, per_s=10))) == []
