"""Cloud -> local -> none fallback. Both backends speak the OpenAI-compatible /v1/chat/completions API,
so cloud gateways, llama.cpp `llama-server`, Ollama (:11434/v1) and LM Studio all work."""
from __future__ import annotations
import json, socket, urllib.request
from dataclasses import dataclass
from typing import Callable, Protocol

class Backend(Protocol):
    name: str
    def complete(self, messages: list[dict]) -> str: ...

@dataclass
class OpenAICompat:
    name: str
    base_url: str            # e.g. http://127.0.0.1:8080/v1  (local Qwen via llama-server)
    model: str
    api_key: str | None = None
    timeout: float = 30.0
    def complete(self, messages: list[dict]) -> str:
        body = json.dumps({"model": self.model, "messages": messages, "temperature": 0.2,
                           "max_tokens": 400}).encode()
        req = urllib.request.Request(self.base_url.rstrip("/") + "/chat/completions", body,
                                     {"Content-Type": "application/json"})
        if self.api_key:
            req.add_header("Authorization", f"Bearer {self.api_key}")
        with urllib.request.urlopen(req, timeout=self.timeout) as r:
            return json.load(r)["choices"][0]["message"]["content"]

def internet_up(host: str = "1.1.1.1", port: int = 443, timeout: float = 1.5) -> bool:
    try:
        socket.create_connection((host, port), timeout=timeout).close()
        return True
    except OSError:
        return False

class LLMRouter:
    def __init__(self, cloud: Backend | None, local: Backend | None,
                 online_check: Callable[[], bool] = internet_up):
        self.cloud, self.local, self.online_check = cloud, local, online_check

    def complete(self, messages: list[dict]) -> tuple[str, str] | None:
        """Returns (text, backend_name) or None if no LLM is reachable (caller uses templates)."""
        order = []
        if self.cloud and self.online_check():
            order.append(self.cloud)
        if self.local:
            order.append(self.local)
        for b in order:
            try:
                return b.complete(messages), b.name
            except Exception:
                continue
        return None
