# Recovery validation

This checkpoint validates durable JVM workflow state and conservative restart cleanup. It does not establish live VPN behavior, Android process-death behavior, or power-loss durability.

From android/ in PowerShell:

    .\gradlew.bat :core:test :simulation:test --no-daemon --console=plain
    .\gradlew.bat :simulation:run --args=--recovery --no-daemon --console=plain

The recovery demo should print:

    Restart recovery: RecoveryReport(resolved=1, unresolved=0)
    Target restored after restart: true
    Duplicate execution rejected: true
    Total apply effects: 1

It creates a new temporary directory and prints the workflow.json path so the persisted records can be inspected. It replaces the coordinator and reopens the file store while retaining the simulated enforcer's receipt ledger. It does not restart a real Android process or test a live VPN.

## Automated validation matrix

| Boundary | Assertion |
| --- | --- |
| Intent commit fails | No enforcer call; no action/cooldown partially committed |
| Crash after intent, before apply | Pending intent is cancelled after authoritative NotApplied; never replayed |
| Crash after apply, before saving receipt | Recover existing receipt, confirm rule removal, total effect count remains one |
| Receipt commit fails | Intent survives on disk; later reconciliation resolves it |
| Repeated restarts | Model/action budgets remain consumed; old action never reapplied |
| Different coordinators/store handles | Same-process operation lock plus database transaction prevents duplicate dispatch |
| Clock epoch changes | Old rule removed; old monotonic timestamps never extend rule duration |
| Destination cooldown across restart | Start a fresh conservative 60-second cooldown in the new epoch |
| Unknown enforcement or inspection timeout | Keep incident unresolved and prevent new dispatch |
| Removal throws or falsely claims success | Confirm via inspection; retain pending removal for retry |
| Changed action digest/receipt | Reject identity mismatch; do not remove an unrelated rule |
| Verification fails | Persist removal intent, confirm local rule inactivity, retain original failed verification |
| Approval | Resume only in its original runtime; revalidate policy/evidence/deadline; consume approval with action intent |
| Audit or budget rewrite | Reject transaction and preserve previous committed snapshot |
| Corrupted/unsupported snapshot | Fail closed without replacing authorization history |
| Abandoned temporary file | Read last committed snapshot, not partial replacement |
| Recovery result commit fails | Never report durable success; retained intent resolves on retry |
| Action already expired before recovery | Still recover lost receipt and record rule inactivity |

Disk integration tests use real coroutine scheduling around real file I/O; the rule clock is injected and no expiry test sleeps. Pure timeout/cancellation tests use virtual coroutine time and the memory adapter. Fault injection deliberately terminates execution using an Error at a chosen boundary; it is not evidence of operating-system power-failure guarantees.

## Storage design

WorkflowStore transactions atomically save the incident, action intent, approval consumption, cooldown and audit events. A global snapshot revision and incident revisions are persisted. Timeline prefixes and consumed history cannot be rewritten through the adapters. Action IDs are retained after resolution, so a duplicate cannot reset a budget or resurrect a rule.

FileWorkflowStore is a JVM validation adapter: a versioned JSON snapshot, file lock, forced temporary-file write, and atomic replacement. Unsupported atomic replacement fails. File operations run on Dispatchers.IO. It assumes trusted local storage and one active application process; no defense against manual file deletion, hostile filesystem tampering or directory-entry loss after power failure is claimed. Snapshot size is bounded to 16 MiB; reaching the limit fails explicitly. Evidence retention/compaction is not implemented.

RoomWorkflowStore is an Android adapter with a version-one snapshot table and separate append-only timeline table, written in one Room transaction. The initial snapshot keeps the authorization contract small; normalized evidence tables can follow measured query/retention needs. No destructive migration fallback is configured. Later schema changes must export schemas and add tested migrations.

Recovery examines every tracked unresolved action and every active rule from a prior runtime. It never blindly redelivers an old proposal. NotApplied is meaningful only when the enforcer can authoritatively report it; loss of the receipt ledger must return Unknown. Successful recovery stores a reconciliation record whose scope is explicitly local enforcer state, separate from endpoint verification. Live connectivity restoration needs independent endpoint tests in M2.

## Android validation gate

Once an Android SDK platform 36 and compatible device/emulator exist:

    .\gradlew.bat -PwithAndroid=true :storage:assembleDebug :storage:assembleDebugAndroidTest
    .\gradlew.bat -PwithAndroid=true :storage:connectedDebugAndroidTest
    .\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug

Two Room instrumentation tests are included: database close/reopen with preserved budget/timeline, and an audit insert failure that must roll back a previously saved candidate snapshot. They are not considered passed until executed on Android.

The Room adapter is not yet wired into the existing Compose demo. The UI still uses per-run in-memory simulation. Next integration must use one application-scoped store and enforcer, run recovery before reporting rule state, restore timeline data from storage, and then exercise actual process recreation. Do not treat repeated button presses in the current UI as persistent recovery validation.

Reference for Room 2.8.4: https://developer.android.com/jetpack/androidx/releases/room
