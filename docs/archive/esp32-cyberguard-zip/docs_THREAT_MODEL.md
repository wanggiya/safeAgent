# Threat model (v0)
In scope: nearby Wi-Fi attackers (deauth, evil twin), hostile networks (MITM, captive-portal phishing),
BLE stalking/trackers, malicious/sideloaded Android apps, risky settings, phishing links (URL check).
Out of scope: nation-state implants, firmware attacks on the phone, kernel exploits.
Attacker-controlled inputs: SSIDs, BLE names, URLs, app names -> prompt injection risk -> see AGENTS.md rule 3.
Safe actions only: notify, explain, suggest "leave this Wi-Fi", suggest VPN/airplane mode, open settings,
(Android) prompt to uninstall an app. No auto-counterattack.
