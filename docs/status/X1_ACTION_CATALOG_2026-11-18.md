# X1 action catalog — 2026-11-18

Implemented pure core/actions/ActionCatalog.kt and separate PolicyEngine
recommend/evaluateCatalog methods. This is the X1 foundation only:descriptive
recommendations,not ValidatedAction or an executable catalog. X2 app cards,
guided Android navigation/rechecks,models and network enforcement are not added.
No dependency,sensor protocol,detector rule,firmware or storage-schema changes.

## Behavior

| Finding/context | Primary recommendation |
|---|---|
| Every radio kind,including UNKNOWN,in LIVE or SIMULATION | Explain;closed radio-kind target |
| LIVE posture REVIEW,all14 check IDs | Review settings;core-derived SettingsTarget and recheck CheckId;USER actor only |
| Posture UNKNOWN or SIMULATION REVIEW | Explain;closed check-ID target |
| Posture PASS/OBSERVED | None |

Eight catalog entries:explain,notify,optional manual save evidence,guided settings,
three unimplemented temporary domain/app/link actions,and a forbidden silent-device
change entry. The last four provide no executable behavior. No automatic sensor
channel command is included. Template text is represented by fixed keys only.

Simple is default,including invalid persisted level values. Careful has the same
enabled subset while temporary actions are unimplemented. Expert additionally
permits the manual save-evidence recommendation;existing automatic A5 persistence
is unaffected. Notification recommendation requires consent and LIVE radio scope;
Android permission/channel checks remain necessary at the adapter. SIMULATION
cannot request real-device settings guidance or notify a live alert.

Policy rejects unknown actions,MODEL-origin selections,any target override,mode
mismatch,Tier D,unimplemented actions,disabled levels,inapplicable targets,guidance
without user interaction,simulation guidance,notifications without eligibility,and
unexpected TTLs. No caller flag unlocks Tier B. Its placeholder metadata requires
Undo and1..60s bounds;existing Policy.maxTtlSeconds remains60. The original X0
one-hour examples are not implemented or enabled. Existing network simulation
validation remains separate and unchanged. Catalog IDs cannot authorize its
temporary_destination_block path. See ADR-24 and THREAT_MODEL.md.

Context actor/mode/consent values are supplied by trusted adapters,not inferred
from model JSON. Returned recommendation DTOs are not security capabilities.
No catalog code receives an Enforcer,Android intent,shell,model or write handle.

## Verification

Windows,from android:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' :core:test :simulation:test --console=plain --no-daemon
```

Real output:BUILD SUCCESSFUL in1m43s;8 actionable tasks:7 executed,1 up-to-date.
XML:305 JVM tests(270core/35simulation),0 failures/errors/skips.26 new catalog
tests,including4 radio-kind and14 posture-check parameterized invocations.
These cover both modes/all statuses/levels,all12 catalog rejection reasons,
closed targets,notification consent,TTL bounds,default levels,immutable catalog
lookup and preservation of the existing network validation contract. Every
posture settings mapping is checked against the existing auditor's mapping.

WSL existing Ubuntu environment,from repo root:

```powershell
wsl -d Ubuntu --exec bash -lc 'cd /mnt/e/wkspc/project/safeAgent/tools/host && .venv-wsl/bin/pytest -q'
```

Real output:160 passed in2.88s. Shared replay expectations remain green in both
Python and Kotlin;no fixtures were changed to obtain a pass.

Windows app integration,from android:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :app:assembleDebug :app:lintDebug --console=plain --no-daemon
```

Real output:BUILD SUCCESSFUL in2m14s;96 actionable tasks:23 executed,73 up-to-date.
No APK install,phone test,firmware build/flash,VPN activation or model call was
needed or performed. This is not a claim that X2 UI/actions work on the phone.
Phase2 live-radio gates remain open. No new runtime dependency.

## GitHub preparation scope

Read-only git ls-remote observed origin/main at
f54c51e9b70cccfcd74e50944d13b320fa7986da and no published feature branches.
X1 is on feature/x1-action-catalog,whose parent is X0 commit09a4570.
Publishing this branch also publishes the11 prior local checkpoint commits.
Before X1 commit,all200 unique outgoing historical blobs/128 touched paths were
reviewed with credential-pattern/generated-path checks:0 matches,0 excluded paths,
0 AI Co-Authored-By trailers. This heuristic scan is not proof of secret absence.
X1 candidates receive a separate explicit path/hash review;rerun the outgoing
history scan after commit. Ignored artifacts/x1 retains local audit output.

Prepare a feature-branch publication,not a direct main update. No force push,
merge or remote access-control change. CODEOWNERS routes review to wanggiya but
does not itself enforce write restrictions;GitHub permission/ruleset settings
were not inspected by this task. Main's remote SHA must be checked again at
publication. User requested preparation;no actual push is performed by X1.

After the local checkpoint,run a non-writing push rehearsal and confirm remote
refs remain unchanged:

```powershell
git push --dry-run origin HEAD:refs/heads/feature/x1-action-catalog
git ls-remote --heads origin
```

For an X1-only PR,the eventual base is feature/x0-action-agent-plan(09a4570),which
is currently unpublished;that base must also be published before such a PR can
be created. A PR straight to main would include all earlier local checkpoints.
Do not silently present that aggregate as an X1-only change. Once publication is
explicitly requested,the concrete feature push is:

```powershell
git push -u origin feature/x1-action-catalog
```

Dry-run/auth results and final local commit ID are reported after checkpointing;
a successful dry run cannot prove that every server rule will accept a real push.
