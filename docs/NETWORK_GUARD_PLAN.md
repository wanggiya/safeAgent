# Network Guard evaluation and implementation plan

N1 decision,2026-11-18 America/New_York. Research only; no VPN implementation,
dependency installation,network interception or phone setting change. N2/N3 behavior
below is planned and **UNTESTED**. Phase2 live-radio gates remain open.

## Decision

Build DNS-scoped filtering before attempting a full-traffic firewall. Use Android
VpnService for user consent and interface ownership. Prefer **HevSocks5Tunnel
2.20.0 as the packet-engine spike candidate**, not an adopted dependency yet.
It avoids designing our own TCP/IP stack; a local DNS-only adapter remains necessary.
Proceed first with dependency-free policy/lifecycle tests; validate the native
engine separately before a consented DNS-filtering prototype can claim active status.

DNS blocking cannot implement the existing exact IP/port/transport temporary-block
contract. N3 needs a separate full-route engine/enforcer review. Keep its action
capability disabled until independently verified. No LLM,radio or posture finding
may switch on filtering or add a rule. See ADR-21 in DECISIONS.md.

## Current platform baseline and constraints

Repo app minSdk26,targetSdk36,compileSdk36; only the existing Samsung Android13
phone has prior app validation. API34+ foreground-service behavior needs additional
emulator/device coverage; Android13 success cannot verify target36 lifecycle rules.
Current manifest has neither INTERNET nor a VpnService declaration. No VPN exists.

Android permits one active VPN per user/profile; another VPN can displace ours.
Use the system prepare/consent flow,foreground lifetime and revoke cleanup. N2
must explain the conflict before starting and never activate in the background
without user intent. These are platform requirements,not verified app behavior.
[Android VPN guide](https://developer.android.com/develop/connectivity/vpn).

For target34+,evaluate systemExempted eligibility only after VPN preparation and
configuration;declare its required permission/type when applicable. Do not reuse
the USB connectedDevice service type for VPN work or request unrelated roles to
qualify. A rejected foreground start must leave the interface closed.
[Foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types#system-exempted).

Route only the virtual DNS endpoints (/32 IPv4,/128 IPv6),not default routes.
Account for both families:an unconfigured family can be blocked by default.
Use explicit family configuration as necessary;prove ordinary non-DNS IPv4 and
IPv6 traffic still takes the intended underlying path. Avoid overlapping virtual
addresses with the real network. [VpnService.Builder](https://developer.android.com/reference/android/net/VpnService.Builder).

Do not silently downgrade system Private DNS. Detect supported LinkProperties
state;refuse an unsupported active/strict configuration rather than alter it or
send its queries to plaintext upstreams. In-app DoH/DoT,custom resolvers and direct
IP traffic remain outside the proposed DNS scope. Detecting every bypass is not
promised. [Private DNS properties](https://developer.android.com/reference/android/net/LinkProperties#isPrivateDnsActive()).

TCP DNS is a readiness requirement,not optional polish. Tests must include UDP
truncation and TCP retry,large messages and multiple framed requests. A UDP-only
demo may be labelled experimental but cannot satisfy N2's filtering gate.
[RFC7766](https://www.rfc-editor.org/rfc/rfc7766).

## Candidates and evidence

Primary sources inspected 2026-11-18 local /2026-11-19 around02:41 UTC. Dates below
are observed upstream commits/releases,not maintenance guarantees,security audits
or device benchmarks. GitHub latest-release404 means no latest published release
returned by that endpoint,not an archived or abandoned project. All five repos
reported archived=false. No performance or vulnerability-free claim is made.

| Candidate | License/source capability | Integration cost and decision |
|---|---|---|
| Android APIs alone | Platform routing/lifecycle;no packet-to-socket engine | Select for service ownership,not as a TCP/IP forwarder. |
| [HevSocks5Tunnel](https://github.com/heiher/hev-socks5-tunnel/tree/75dbc1e9ace6c70d3d1b94df7c283efe1de7effc) | MIT root;upstream describes IPv4/IPv6,TCP/UDP,Android JNI;release2.20.0 Nov13 | Preferred spike. C/NDK,SOCKS5 dependency boundary,private config and native lifecycle need validation. Neither DNS policy nor a ready local firewall. |
| [Outline SDK](https://github.com/OutlineFoundation/outline-sdk/tree/ff3fcd3bf7571967a6e2fa324e93f242505f514a) | Apache-2.0 root;lwip2transport connects IP packets to TCP stream/UDP handlers | Runner-up. Go/cgo/mobile bindings;singleton lifecycle and UDP cleanup need review. SDK go.mod pins go-tun2socks1.16.11;not a Kotlin-only library. No safeAgent IPv6 test. |
| [Intra](https://github.com/Jigsaw-Code/Intra/tree/7bc64a4867ea7531d5f9b27c8169efedb3baea8d) | Apache-2.0 root;Android DNS/DoH app;Go tunnel uses Outline SDK TCP/UDP paths | Useful architecture reference,not selected as a full-app fork. App-specific resolver,telemetry and other behavior would need removal/review;do not assume DNS-only routes from its product description. |
| [Firestack](https://github.com/celzero/firestack/tree/525c343dde616e2543497b6dea4ef0f3fc2ebcde) | MPL-2.0 root;project describes TCP/UDP,DNS and WireGuard using gVisor | Broad engine,high Go/binding/dependency surface for first DNS scope. Deferred;MPL file-level duties and transitive licenses need review. IPv6 behavior must be tested. |
| [NetGuard](https://github.com/M66B/NetGuard/tree/166df969c3cedd7023c13613d9816c185702c6c9) | GPL-3.0-or-later per source license notice;project describes IPv4/IPv6 TCP/UDP | Existing app reference,not an SDK adoption. Avoid copying app code into this prototype;distribution/license integration and native engine audit remain unresolved. |

Snapshot revisions/maintenance evidence:

| Repo | Reviewed revision | Observed commit / release UTC |
|---|---|---|
| hev-socks5-tunnel | release2.20.0 `75dbc1e9ace6c70d3d1b94df7c283efe1de7effc` | tag commit2026-11-13T12:29:00Z;release13:06:16Z. Observed main `4702e9ad2815f3a04e2af63b2e7eb36e861c9c86`,Nov18;do not adopt moving main. |
| outline-sdk | `ff3fcd3bf7571967a6e2fa324e93f242505f514a` | 2026-11-10T20:59:33Z;old Jigsaw URL redirects to OutlineFoundation. |
| Intra | `7bc64a4867ea7531d5f9b27c8169efedb3baea8d` | 2026-09-16T17:53:56Z;latest-release endpoint404. |
| firestack,n2 branch | `525c343dde616e2543497b6dea4ef0f3fc2ebcde` | 2026-10-25T19:58:26Z;latest-release endpoint404. |
| NetGuard | `166df969c3cedd7023c13613d9816c185702c6c9` | 2026-08-01T21:26:50Z;release2.337 Aug1. |

### Candidate pin/license boundary

Hev2.20.0 gitlinks inspected,with their license files:

| Path/repo | Pinned gitlink | Observed root license |
|---|---|---|
| src/core,heiher/hev-socks5-core | `b43fa857fb39c854da01d13bc55eded66b4f4a3b` | MIT |
| third-part/hev-task-system | `ded55c412b3951bc7decb5cb3b9135701e762998` | MIT |
| third-part/lwip,heiher/lwip | `8115cd6150ab32500db3d4d8bd8ad7ec6648534c` | BSD-3-Clause style COPYING |
| third-part/yaml,heiher/yaml | `0c82efd10dc67b9e7f159d2c7f5d1dc3c1b5bc11` | MIT |

This is an initial inventory,not every-file/transitive license clearance. Before
adoption:enumerate actual Android-linked files,retain notices,check recursive
dependencies,pin NDK/compiler/ABIs,build from source and record source/artifact
hashes. Do not download a floating prebuilt AAR into production. No root project
LICENSE was found;this evaluation does not select a distribution license or import
copyleft code. No dependency has been added by N1.

Native source checks matter beyond feature lists:the reviewed JNI start creates
a worker;it is not proof of packet readiness. Stop calls pthread_join,so coroutine
cancellation cannot guarantee native shutdown. Require off-main-thread close/stop,
bounded caller wait and an engine lease preventing replacement while an old worker
may survive. No Thread.stop or forced native termination.
[Pinned JNI](https://github.com/heiher/hev-socks5-tunnel/blob/75dbc1e9ace6c70d3d1b94df7c283efe1de7effc/src/hev-jni.c).

## Planned structure

```mermaid
flowchart TD
  UI[Explicit Start and system VPN consent] --> S[app network VpnService owner]
  S --> T[TUN routes only virtual DNS endpoints]
  T --> E[Candidate packet engine: TCP and UDP]
  E --> D[Bounded local DNS adapter]
  D --> P[core DNS rules: explicit user configuration]
  P -->|allow| U[Protected upstream socket on selected underlying network]
  P -->|block| R[Local DNS response]
  U --> E
  R --> E
  D --> M[Bounded numeric status: no query-name history by default]
```

Hev needs a **local**,bounded SOCKS5 endpoint;it is not a remote proxy service to
be deployed. Bind loopback on an ephemeral port with per-session unpredictable
credentials;other apps are untrusted clients. Accept only the chosen virtual DNS
addresses and port53;reject every non-DNS CONNECT/UDP target and model-supplied URL. Support TCP streams
and UDP associations,then apply DNS rules before upstream access. Disable mapped
DNS,script features and unrelated transports. Do not implement our own TCP stack.
An engine does not make this adapter free:it is an explicit N2 integration risk.

- `android/core/.../network/`:planned pure DNS rule/canonicalization/decision types,
  parser budgets and lifecycle state model. No Android/Room/JNI import.
- `android/app/.../network/`:planned service,consent,underlying-network selection,
  bounded DNS adapter,engine bridge and foreground status. Pin/store native source
  separately only if the spike passes. Models never receive these handles.
- `android/simulation/`:fake DNS upstream/engine/clock and fault scenarios.
- `android/storage/`:no initial browsing/query log. Persist explicit rules only
  when a reviewed schema/privacy change is separately implemented.

State contract:OFF -> CONSENT_REQUIRED -> STARTING -> DNS_FILTERING_LIMITED;
failure -> DEGRADED/STOPPING -> OFF only after verified interface cleanup. Start
is not active until engine readiness and owned resolver probes succeed. Cached
preferences never restore an active status. No always-on/lockdown support at first;
set SUPPORTS_ALWAYS_ON=false metadata on API27+,and test an explicit user-start
guard on API26 where that opt-out has no effect. Do not override administrator restrictions. Revoke,
process death and replacement VPN require explicit loss-of-filtering status.
[VpnService lifecycle/metadata](https://developer.android.com/reference/android/net/VpnService#SERVICE_META_DATA_SUPPORTS_ALWAYS_ON).

Initial rule input is manually configured,not generated by A6 or a model. Use
exact normalized DNS names initially;allowlist wins over blocklist;no substring
matching,URLs,regex or implicit suffix wildcard. Case/trailing-dot/ASCII rules,
punycode handling and invalid inputs need tests before activation. DNS refusal
must not be described as IP containment,malware confirmation or cache eviction.

Initial lab upstream is an owned resolver on an explicitly selected test network.
No default commercial resolver or remote VPN gateway is selected by N1. Check
socket protection and binding before use;rebuild safely on network changes. Do
not replace configured encrypted DNS with plaintext to make a demo work. If a
supported resolver cannot be established,show off/degraded and clean up routes.

Proposed budgets for the spike,not measurements:64 in-flight DNS transactions,
32 TCP sessions,5s upstream deadline,bounded16-bit DNS message size and explicit
UDP-size/fragment policy. Bound compressed-name depth/pointer traversal,labels,
question count and response matching;reject malformed messages safely. Native
session caps must be configured as well;outer Kotlin limits alone do not bound C
allocations. Log counters/enum failure causes,not names,answers or packet dumps.

## N2 sequence and acceptance gates

N2-A implements ASCII DNS name matching with case folding and a single optional
trailing dot. International names must be supplied in ASCII A-label form. The
matcher treats those labels literally and leaves IDNA conversion to the input
layer. The simulator uses synthetic request handles and an injected sequence of
virtual time advances. Packet parsing, resolver transport, consent and actual
interface cleanup remain for the later stages.

1. **N2-A software foundation:**pure explicit-rule policy,scope/state model and
   simulated resolver/engine failures. No real routes or VPN activation. Prove
   default no-rule behavior,allowlist precedence,normalization,malformed inputs,
   timeouts,queue bounds and stale callbacks after Stop. This can run on Windows
   without a phone or board. No native dependency is needed for this substep.
2. **N2-B isolated engine spike:**reproducible pinned source build,license/ABI
   inventory and local DNS adapter. Validate both TCP/UDP and both IP families,
   session limits,start failure,close/stop race and readiness/cleanup. Reject the
   candidate and revisit ADR-21 if these fail;do not silently substitute a moving
   library. No general-use active filtering before this gate.
3. **N2-C consented phone prototype:**manifest/INTERNET/BIND_VPN_SERVICE and eligible
   foreground permissions,type handling,Start/Stop/UI,scoped routes and owned
   resolver. Android13 phone plus API34/36 emulator/device checks. No always-on,
   automatic startup,remote proxy or LLM action. Device consent occurs only here.
4. **N3 remains separate:**full-traffic forwarding,ValidatedAction-only exact
   destination enforcer,existing-flow semantics,expiry and independent verification.
   DNS filtering must not be adapted as a fake implementation of that contract.

| Gate | Required evidence before N2 acceptance | Validation mapping |
|---|---|---|
| DNS rules | Owned blocked name refused;allowed control succeeds;allow override;no-rule pass-through;UDP truncation -> TCP retry;large answers/multiple framed requests | V01,V05,V13 |
| Routing | IPv4/IPv6 DNS over UDP/TCP;ordinary direct-IP TCP/UDP/QUIC controls unchanged;in-app DoH/DoT/custom DNS bypass labelled,not falsely counted as blocked | V05,V06 |
| Ownership | Consent deny/revoke,other VPN takeover,Stop,process kill/restart,late callbacks and native stop stall;no active status or duplicate worker without proof | V07,V09,V14 |
| Upstream | Wi-Fi/cellular switch,offline,timeout,wrong transaction/question/source,untrusted DNS compression;no silent plaintext fallback | V07,V14,V15 |
| Policy boundary | DNS-only configuration cannot create temporary IP rules;radio/posture/model output cannot activate service or change rules | V08,V11 |
| Privacy/resources | No query-name logs by default;bounded outstanding state/queues/native sessions;measure CPU,RAM,battery,latency and cleanup on this phone before claiming suitability | V14,V15 |

Use an owned DNS server and separate allowed/blocked HTTP endpoints with unique
test names and request IDs. Correlate client attempts,DNS-server receipt and
endpoint receipt;account for DNS caches and TTL. A failed browser load or VPN icon
is not independent proof of blocking. Record raw counts/failures,not invented
latency/throughput targets. No live test above was run in N1.

## Reproduction and status

Primary reading:Android links above;[Hev release](https://github.com/heiher/hev-socks5-tunnel/releases/tag/2.20.0),
[Hev config](https://github.com/heiher/hev-socks5-tunnel/blob/75dbc1e9ace6c70d3d1b94df7c283efe1de7effc/conf/main.yml),
[Outline module](https://github.com/OutlineFoundation/outline-sdk/blob/ff3fcd3bf7571967a6e2fa324e93f242505f514a/go.mod),
[Outline packet device](https://github.com/OutlineFoundation/outline-sdk/blob/ff3fcd3bf7571967a6e2fa324e93f242505f514a/network/lwip2transport/device.go),
and candidate pinned trees/license files. Public GitHub API metadata and source
reads are retained only in ignored artifacts/n1. One network read failed under
sandbox WinError10013;approved read-only retry succeeded. No upstream code executed.

N1 completes the comparison/decision/plan only. Engine builds,license clearance,
performance,phone routing and all N2/N3 gates remain **UNTESTED/UNVERIFIED**.
No source runtime change,dependency addition,APK install,ADB command,board use
or network-setting change occurred. Tests are not rerun for documentation only;
verify document links,revision identifiers,diff hygiene and local Git checkpoint.
