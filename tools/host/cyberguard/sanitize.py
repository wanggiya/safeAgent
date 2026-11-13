import re
_CTRL = re.compile(r"[\x00-\x1f\x7f]")
def clean(s: object, limit: int = 64) -> str:
    """Neutralise attacker-controlled strings before they go near an LLM prompt."""
    return _CTRL.sub("?", str(s))[:limit]

def redact_mac(m: str) -> str:
    parts = str(m).split(":")
    return ":".join(parts[:3] + ["xx"] * (len(parts) - 3)) if len(parts) == 6 else "redacted"
