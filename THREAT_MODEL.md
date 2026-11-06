# Threat model and security claims

## Assets
Phone connectivity and availability; user privacy; enforcement policy; model/backend credentials; incident integrity; accessory identity and approval keys.

## Initial adversaries
1. A network destination producing suspicious patterns visible to our collector.
2. An application generating unwanted traffic routed through our VPN.
3. Malicious text in network metadata, logs, or external reputation responses attempting prompt injection.
4. A faulty or manipulated model proposing excessive or unsupported responses.
5. A party replaying or altering accessory messages.

## Trust boundaries
Android OS and VPN routing are trusted for the initial experiment. Other apps/network data are untrusted. Model output is untrusted until validated. Backend transport and identity require authentication. USB connection alone is not authentication. Lab ground truth must not depend on the agent's own narrative.

## Permitted initial actions
Notify; inspect bounded local metadata; consult explicitly configured reputation source; propose or apply an exact-destination temporary block within an enabled policy; verify; remove/expire own rules. Human approval requirements must be explicit in policy, not improvised by the model.

## Exclusions
No promise of kernel/root compromise detection, malware removal, full TLS inspection, arbitrary cross-app memory access, defense against every zero-day, or independent accessory enforcement of the phone's network. No arbitrary shell tools, destructive remediation, or automatic permission escalation in the MVP.

## Failure consequences
False positive: legitimate connections blocked. False negative: unwanted traffic allowed. Excessive inference: battery drain or resource contention. Memory poisoning: bad incident becomes a future rule. Log leak: browsing destinations exposed. Hardware loss: approval key remains enrolled unless revoked.

## Controls and residual risk
Bound block scope/duration, validate proposals, support rollback, minimize data, cap resources, quarantine learned cases, use authenticated replay-resistant accessory messages, and separate development keys. Hardware receipts only attest to submitted records; a compromised phone can omit or falsify observations. A button without trusted display cannot establish informed approval of arbitrary text.

## Claims permitted after testing
Use precise wording: 'blocked these scripted destinations under these tested conditions'; 'identified X of Y labeled scenarios'; 'accessory rejected these altered/replayed requests.' Do not generalize a small demonstration into universal protection.
