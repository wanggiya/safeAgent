# Using OpenAI Platform credits from Codex CLI

Checked against official documentation on November 2, 2026. This guide describes setup; no account was signed in and no paid request was made while preparing it.

## Billing distinction
Codex signed in with a ChatGPT account uses that plan's Codex entitlement. Codex signed in with a Platform API key uses standard API billing through the key's organization/project. An eligible active Platform credit balance can cover eligible API usage under its terms; the guide cannot verify your balance, expiry, model access or grant restrictions. ChatGPT credits and Platform API credits are different balances.

Sources: https://learn.chatgpt.com/docs/auth and https://learn.chatgpt.com/docs/developer-commands

## Setup for Ubuntu/WSL Bash
Use your Ubuntu 24.04 WSL terminal for the commands below. If Codex is missing, install it using the current official CLI setup page: https://developers.openai.com/codex/cli . Verify `codex --version` and `codex login --help` before changing authentication.

1. In https://platform.openai.com/ select the organization/project with your credits. Check Billing and Usage, credit expiry and permitted models.
2. Create a project API key at https://platform.openai.com/api-keys . Never paste the key into chat, Git, project documentation, screenshots or a command literal saved in shell history.
3. Exit any running interactive Codex session, then run:

```bash
codex logout
read -rsp 'OpenAI API key: ' OPENAI_API_KEY
printf '\n'
export OPENAI_API_KEY
printenv OPENAI_API_KEY | codex login --with-api-key
unset OPENAI_API_KEY
codex login status
```

The key prompt is hidden in Bash. Codex can retain authentication after login; unsetting the variable does not revoke the key or remove Codex's stored credential. Protect your OS account/credential storage. Existing CLI/IDE authentication may be shared, so changing sign-in can also affect your IDE integration.

4. Verify status indicates API-key authentication. Start inside the project directory with `codex`, or use `codex exec "Read docs/TODO.md and summarize the first milestone; do not edit files."` in a trusted repository. This model invocation incurs usage; account/model availability is still required.
5. Check Platform Usage for the same project after a small task. If a grant does not apply, eligible usage may be charged to other configured billing; do not assume the session stops at your intended personal spend.

## Return to ChatGPT billing
```bash
codex logout
codex login
codex login status
```
Follow browser sign-in. This changes authentication; it does not transfer credits between products.

## Troubleshooting
- Command missing: complete official installation inside the environment you actually use; Windows and WSL installations can differ.
- Unrecognized login option: inspect installed CLI version/help and update using official installation guidance.
- 401: check key validity, permissions and selected project; never print the secret to diagnose it.
- 429/quota: check the error details, organization/project billing, grant validity and model limits; a ChatGPT subscription alone is not proof of API funds.
- Unexpected balance: verify active authentication with `codex login status` and compare the Platform project, usage and billing records.
- No hard spending guarantee: treat dashboard budgets/alerts according to their documented behavior; add request/token/time limits to your application and monitor actual usage.

## Development versus deployed agents
Codex CLI helps write/test this project. It is separate from the runtime harness protecting the phone. The deployed app should use its configured local model or an authenticated backend. Keep a shared OpenAI API key on the backend, never in a distributable APK or ESP32 firmware. Provider selection must not weaken local enforcement. Each runtime investigation needs its own cost/token budget.
