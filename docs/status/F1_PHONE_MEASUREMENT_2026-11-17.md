# F1-M phone measured stream — 2026-11-17

User-supplied evidence, not an independently observed controlled recording.
Measurement metadata reached the phone, but clean stream acceptance failed.
F1-M remains DOING; A2 intermittent syntax/sequence-loss investigation stays open.
No production edit, test rerun, app install, flash, commit or push in this turn.

Initial valid timestamp289490377 ms to report292908439 ms:3418062 ms,
56m58.062s. One connection, zero interruptions;9947 valid events,2 JSON_SYNTAX
rows,6 missing positions. No missing seq fields,duplicates,older seq or clock
rollbacks. Zero findings does not establish attack absence or protection.
Hopping acknowledged; quality correctly DEGRADED for rejected rows/sequence gaps.

6382 measured rate samples/0 legacy. Last window1000 ms,raw count19;
last deauth subtype0/disassoc0 are separately retained from the last deauth row,
not necessarily the same window as last raw count (which can be beacon data).
3190 deauth samples,max normalized per_s22,last ch4/per_s0. Sensor uptime3423561 ms.
No measurement-consistency rejection reported for accepted rows.

Last heartbeat boot totals:rx_invalid0,rx_other_channel0,paused_ms155452,
discarded_windows115,tx_oversize0,tx_backpressure0,tx_short_write0,channel_errors0.
RF sampling pauses/partial-window discards are not serialized sequence drops.
Last heartbeat is not independent proof of byte delivery.

Serial API read/enqueued/delivered1554231 bytes each; failed enqueue, active
undelivered,closing discard,pending all0. Framer input1554231,rows9949,
payload1544282+delimiters9949=1554231; no oversize/partial discard/pending.
9947 valid+2 rejected accounts for all9949 framed rows. No explicit phone queue
or framer loss observed; counters start at serial API and cannot prove upstream
firmware/driver delivery or identify the failure location.

Both rejected rows225 bytes at290003188 and292538391 ms, PREFLIGHT stage:
first/last boundary OBJECT,objectBalance1,arrayBalance0,unclosedString=true,
danglingEscape=false,rawStringControls0. First about8m32.811s after initial valid;
second about50m48.014s after. Matching shape/length is a clue, not proof of same
content,event type or cause. It describes the scanner's view, not proven firmware
truncation. Bad bytes/types/sequences were not retained. Six missing positions
cannot be mapped to two malformed rows from these aggregates alone.

The earlier timeout regression remains a reproduced/fixed defect; persistent
field failures cannot all be attributed to it. Short Windows success remains
separate evidence, not an hour-long phone reliability pass.

Next: no further blind soak,replug cycles,threshold change or reflash. Move phone
to Windows once and preserve the later private report before restarting/updating.
Review preflight,framer and driver boundaries using synthetic fragmentation/
truncation of the new measurement events. Distinguish reproduced defects from
hypotheses; do not relax validation to hide failures. Further instrumentation must
be bounded and avoid raw identifiers. Git can preserve an honestly incomplete
state; commit/push still requires the user's instruction.
