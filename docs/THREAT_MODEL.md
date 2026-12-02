# Threat model and security claims

M5 software introduces explicit optional HTTPS calls, not model-controlled tools.
Only the shared M4 consent/redaction/reservation route can reach the provider.
Setup changes revoke consent first; endpoint/model are explicit trusted user
configuration, HTTPS-only and no URI credentials/query/fragment. The API key is
sent to that configured host; malicious/mistyped user configuration is not solved
by TLS. No profile is preconfigured and no real API was tested. Untrusted model
text is plain, non-clickable advisory display; action policy/evidence stay separate.
Debug instrumentation can inject fake providers only in a debuggable app; there is
no intent/file/plugin injection path or release activation. Device lifecycle,
network/TLS and setup UI behavior remain UNTESTED during the user's phone upgrade.

M4 privacy boundary sends only typed finding/check/status/severity/source enums,
not arbitrary names, evidence strings or local case identity/hash. V11 tests cover
malicious/private strings in local identity never reaching any prompt field. This
limits prompt injection surface; it does not prove model truthfulness or hide the
generic security check/finding. Consent defaults off; pending cloud responses are
cancelled/revision-checked on revocation via shared process controls. Already-sent
data cannot be recalled. Pure local fallback is not a LAN permission bypass.
Durable atomic reservations limit requests across normal restarts, not across
app-data deletion or compromised private preferences. Clock rollback does not
replenish budget. Cap exhaustion/storage corruption fail closed for cloud calls.

M1 model boundary (2026-11-19): cloud output is untrusted explanation JSON only.
No tools, execution capability or catalog action/target selection. Bounds, strict
explanation fields, delimiter escaping, refusal/truncation handling and no redirects
reduce transport/parser risks; prompt instructions are not a security boundary.
Keystore wrapping does not prevent a compromised app process from using credentials.
Provider truthfulness/availability and real TLS behavior are not established by a
loopback fake server. No app cloud activation until M4 consent/redaction/budgets.

X2 cards never write Android settings. Only explicit user taps open a core-derived
Settings destination,with unavailable/fallback states. Return checks report
observed change,not a fix or causal attribution. Missing/UNKNOWN results cannot
claim verification. Simulation radio cards cannot navigate to device settings.
Daily dismissal preferences contain enum/date flags only;no private app inventory,
model output or raw sensor strings are persisted by this feature. A process restart
drops pending guidance rather than reopening Settings. Recheck tokens prevent
late results from overwriting a closed or newer guide.

X1 catalog recommendations are UI data,not execution capabilities. A trusted
adapter supplies actor/mode/notification-consent context;never derive those trust
flags from model JSON. Any proposed target override is rejected,even if it names
the expected screen. MODE mismatch,unknown/forbidden/unimplemented actions and
simulation device guidance are rejected. Notification eligibility does not bypass
Android permission/channel checks. No sensor configuration or network block is
enabled by X1;the existing default60s network policy limit is unchanged.

N1 design boundary (2026-11-18;UNTESTED):planned DNS refusal does not contain IP
traffic,terminate existing flows or prevent radio disconnections. Direct IP,
custom/in-app encrypted DNS,caches and other profiles can bypass its scope.
Malformed DNS/local proxy clients are untrusted;bound parser/session/queue state
and restrict any local bridge to authenticated DNS-only destinations. Never
downgrade configured Private DNS or silently displace another VPN. A native start
or VPN icon is not proof of filtering. Live N3 exact-destination enforcement stays
disabled. No runtime implementation or device setting change in N1.

A6 boundary (2026-11-18): RADIO/POSTURE observations carry no IP destination and
cannot authorize network blocks, even with a forged ENABLED_RULE_MATCH kind.
Only explanation is enabled in their policy path. Saved first-trigger cases are
historical, not confirmed attacks or current protection state. Process queue loss,
storage failures and lifetime admission caps can leave investigations incomplete;
the real-time detector and existing alerts remain independent. No model or device
operation handle is available to this explanation workflow.

A3 observation UI does not confirm attacks or establish victim impact. Grouping
can combine same-kind/channel observations from different APs and is labelled as
summary aggregation. Unknown types get fixed fallback explanations; raw finding
summary/severity and network identifiers are not displayed or notified. Templates
include benign alternatives and RF/transport limitations. Simulation previews never
notify; current stream quality is separate from historical trigger quality.
In-memory eviction/restart can remove entries. Permission/channel denial prevents
alerts but does not stop the list/detectors; enabling does not replay suppressed
alerts. No automatic remediation/model action. See ADR-18 and A3 status report.

A2 v7 queued-read experiment (2026-11-17): replacing periodic USB bulk-read timeouts
does not establish the old corruption cause or guarantee delivery. Blocking native
read/close may stall; bounded caller wait and a process lease prevent accumulating
replacement readers,without force-killing native workers. Fake lifecycle tests and
offline UI passed; actual USB delivery/cancel remain UNTESTED. Core validation and
data-quality warnings stay strict. See status/A2_QUEUED_READ_2026-11-17.md.

F1-M correction (2026-11-16): firmware source 0.3.0 adds measured windows, subtype
counts, RX validity/channel filtering and explicit pause/drop/error metadata.
Software tests/build pass, hardware UNTESTED. This addresses source-level
measurement gaps; it does not retroactively validate earlier readings or prove
the cause of old JSON failures. Legacy metadata-free events remain approximate.
Even measured counts include retries and cannot prove malicious intent, victim
impact, continuous RF coverage or unique incidents. See ADR-16 and
status/F1_MEASUREMENT_2026-11-16.md.

Radio evidence review (2026-11-16): clean USB data quality does not validate sensor
classification or calibrated rates. Firmware 0.2.2 combines deauth/disassoc counts,
does not normalize actual window duration or bin callbacks by received channel,
and pauses sensing during scans. DeauthFloodRule fires per three qualifying
same-channel observations within 60 s and has no incident grouping/cooldown;
hopping gaps are unobserved time, not proven continuous high traffic. Repeated
triggers are not distinct attacks. Threshold tuning remains F2; no tuning in this
A2 review. See status/A2_V6_RADIO_REVIEW_2026-11-16.md.

## A2 v6 data-quality boundary (2026-11-16)

An uninterrupted USB connection can still carry an incomplete/malformed stream.
Per-connection quality exposes known rejections, sequence anomalies and explicit
phone queue loss; NO_ANOMALIES_OBSERVED is not a security or reliability guarantee.
Serial-API byte accounting cannot prove firmware/driver delivery. Shutdown discards
and concurrent counter snapshots must not be treated as confirmed active loss.
Only bounded numeric/enum syntax metadata is saved, never bad-row bytes or parser
exception text. Root cause of the v5 field errors remains unverified. See
status/A2_STREAM_QUALITY_2026-11-16.md.

## Assets
Phone connectivity and availability; user privacy; enforcement policy; model/backend credentials; incident integrity; accessory identity and approval keys.

## Initial adversaries
1. A network destination producing suspicious patterns visible to our collector.
2. An application generating unwanted traffic routed through our VPN.
3. Malicious text in network metadata, logs, or external reputation responses attempting prompt injection.
4. A faulty or manipulated model proposing excessive or unsupported responses.
5. A party replaying or altering accessory messages.

## Adversaries added 2026-11-13 (radio sensor + posture audit)
6. A nearby radio attacker: deauth/disassoc floods, evil-twin / open clone of a known SSID, beacon floods (fake APs).
7. BLE stalking: an unknown tracker or device that keeps appearing near the user across locations (Phase 2+ spec).
8. A device "loophole": settings or apps that make compromise easier — no screen lock, outdated security patch,
   USB debugging on, unknown-source installs, accessibility/device-admin abuse, user-added CA certificate,
   unexpected VPN/proxy, open Wi-Fi.
9. Attacker-controlled radio strings (SSIDs, BLE names) crafted as prompt injection or JSON injection.
10. A malicious or tampered sensor stream (fake board, altered firmware) — mitigated only after Phase 5 authentication;
    until then the stream is untrusted input that can cause false alerts but must never cause enforcement.

Radio detection limits: the ESP32 sees one 2.4 GHz channel at a time (hopping) — floods on other channels
are sampled ~1/13 of the time unless pinned to the user's AP channel; no 5/6 GHz visibility on ESP32-S3;
rogue-AP detection is heuristic (legitimate mesh/guest networks can look like twins → tune with real recordings).
Initial thresholds (tools/host rules.py): deauth ≥10/s on the same channel for 3 samples within 60 s;
beacon ≥200/s with 60 s cooldown. These are untuned placeholders until task F2.

## Trust boundaries
Android OS and VPN routing are trusted for the initial experiment. Other apps/network data are untrusted. Model output is untrusted until validated. Backend transport and identity require authentication. USB connection alone is not authentication. Lab ground truth must not depend on the agent's own narrative.

## Permitted initial actions
Radio and posture findings: notify, explain, deep-link to the relevant Settings screen, suggest leaving/forgetting a network. Never auto-change settings, never transmit on the radio. Network findings:
Notify; inspect bounded local metadata; consult explicitly configured reputation source; propose or apply an exact-destination temporary block within an enabled policy; verify; remove/expire own rules. Human approval requirements must be explicit in policy, not improvised by the model.

## Exclusions
No promise of kernel/root compromise detection, malware removal, full TLS inspection, arbitrary cross-app memory access, defense against every zero-day, or independent accessory enforcement of the phone's network. No arbitrary shell tools, destructive remediation, or automatic permission escalation in the MVP.

## Failure consequences
False positive: legitimate connections blocked. False negative: unwanted traffic allowed. Excessive inference: battery drain or resource contention. Memory poisoning: bad incident becomes a future rule. Log leak: browsing destinations exposed. Hardware loss: approval key remains enrolled unless revoked.

## Controls and residual risk
Bound block scope/duration, validate proposals, support rollback, minimize data, cap resources, quarantine learned cases, use authenticated replay-resistant accessory messages, and separate development keys. Hardware receipts only attest to submitted records; a compromised phone can omit or falsify observations. A button without trusted display cannot establish informed approval of arbitrary text.

## Claims permitted after testing
Use precise wording: 'blocked these scripted destinations under these tested conditions'; 'identified X of Y labeled scenarios'; 'accessory rejected these altered/replayed requests.' Do not generalize a small demonstration into universal protection.


## Radio detector limits verified in A1 (2026-11-14)

Radio findings are heuristics, not authenticated attack confirmation and never
initiate enforcement. Mixed-security APs can be legitimate. Channel hopping and
state caps can miss evidence. Receivers bound input before parsing; detector state
is bounded by channel range and 2048 SSIDs with 32 BSSIDs each. New identities are
ignored at capacity while retained identities can update. No TTL is implemented,
so old AP evidence can persist until reset. Invalid lines, sequence gaps, source
changes and uptime rollback clear evidence; duplicate/older sequence numbers are
ignored. Missing sequence numbers cannot prove continuity. The USB adapter must
reset state at connection boundaries. Synthetic parity checks passed, but real
baseline false-positive tuning remains F2 and live phone integration remains A2.


## A2 transport bounds (2026-11-14; hardware UNTESTED)

Native USB identifiers select the sensor but are not authentication. Only valid
ESP32-source events are consumed. A 64 KiB chunk queue and 8192-byte line bound
limit retained input. Overflow ends a session, invalid lines reset evidence,
15 seconds without valid events triggers retry, and each connection gets fresh
rules. A hostile device can still flood CPU or force retry/denial of service;
these bounds do not prove timing or power safety. No external strings are copied
to live diagnostics or used as commands. The sole configuration command is
structured JSON with locally validated channel 1..11 or hopping. A2 findings are
counted only and cannot authorize enforcement. Physical phone/board power and
reconnect reliability still require the recorded acceptance procedure.

A2 diagnostic v3: rejection details are fixed validation codes and a bounded byte
count, not raw frames, field values or exception messages. Finding diagnostics use
a closed type enum and counts/timestamps only. Such counts do not establish an
attack, unique incidents, or safe thresholds in the field. Repeated rejected rows
reset evidence and may reduce detection coverage; do not silently relax validation
to hide them. Root cause of the user-reported v2 rejections remains unresolved.

A2 v4 saves only numeric/closed-enum diagnostic metadata on the phone, one latest
atomic snapshot capped at 128 KiB, reads bounded/strict UTF-8, with explicit stale
labelling. No raw event, SSID/BSSID or free-text finding summary is retained. An
old saved report never establishes a live connection or protection status. Sensor
mode acknowledgements and sequence counters remain unauthenticated observations.
Numeric deauth evidence reports the firmware's window counts; it does not establish
normalized rates, distinct attackers, or six distinct incidents. Source counting
limitations and still-UNVERIFIED findings are recorded in the batched A2 report.

A2 v5 replaces an independent timeout around channel receive with a select idle
clause to avoid cancelling an already-selected byte chunk while continuing the
same connection. A virtual-time regression reproduces old loss and preserves
new delivery. Actual service cancellation still ends/discards its connection; this
is not a guarantee against sensor/USB loss. Field rejection root cause remains
unproven. See status/A2_RECEIVE_RACE_2026-11-15.md.

## Phone posture v1 limitations (A4, 2026-11-15)

Read-only metadata checks do not inspect app code/messages, prove malware absence,
audit every profile or establish vendor patch support. Patch age depends on device
date and a documented 180-day review heuristic. Installer attribution, accessibility,
admin/CA/VPN/proxy presence and permission combinations are clues, not compromise
proof. Requested install/overlay capability is distinct from an actual grant.
Caps/missing metadata are explicit; UNKNOWN cannot become PASS through absence
of visibility. No automatic remediation or model access to SDK handles. New normal
QUERY_ALL_PACKAGES visibility is scoped to personal local metadata inventory with
manual Run; labels sanitized/bounded, held in memory, omitted from exported summary.
No network upload. See ADR-15 and status/A4_PHONE_POSTURE_VALIDATION.md.
