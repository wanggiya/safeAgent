import argparse, os, sys
from .events import Event
from .agents import Orchestrator
from .llm.router import LLMRouter, OpenAICompat

def build_router() -> LLMRouter:
    cloud = None
    if os.environ.get("CG_CLOUD_URL") and os.environ.get("CG_CLOUD_KEY"):
        cloud = OpenAICompat("cloud", os.environ["CG_CLOUD_URL"], os.environ.get("CG_CLOUD_MODEL", "model"),
                             os.environ["CG_CLOUD_KEY"])
    local = OpenAICompat("local-qwen", os.environ.get("CG_LOCAL_URL", "http://127.0.0.1:8080/v1"),
                         os.environ.get("CG_LOCAL_MODEL", "qwen"))
    return LLMRouter(cloud, local)

def lines(args):
    if args.replay:
        from .sim import replay
        yield from replay(args.replay)
    elif args.simulate:
        from .sim import scenario
        yield from scenario()
    else:
        import serial  # pip install pyserial
        with serial.Serial(args.serial, 115200, timeout=1) as s:
            while True:
                l = s.readline().decode(errors="replace").strip()
                if l:
                    if args.log:
                        args.log.write(l + "\n"); args.log.flush()
                    yield l

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--simulate", action="store_true", help="replay the default fixture")
    p.add_argument("--replay", metavar="FILE", help="replay an NDJSON capture (e.g. protocol/fixtures/*.ndjson)")
    p.add_argument("--serial", help="COM5 or /dev/ttyACM0")
    p.add_argument("--log", type=argparse.FileType("a", encoding="utf-8"),
                   help="append raw serial lines to this NDJSON file (lab recordings -> fixtures)")
    p.add_argument("--no-llm", action="store_true")
    a = p.parse_args()
    if not (a.simulate or a.replay or a.serial):
        p.error("use --simulate, --replay FILE or --serial PORT")
    orch = Orchestrator(None if a.no_llm else build_router())
    for l in lines(a):
        e = Event.from_json(l)
        if not e:
            continue
        for r in orch.handle(e):
            f = r["finding"]
            print(f"[{f.severity.upper()}] {f.kind}: {r['explanation']} (via {r['via']})")
            print("   actions:", [x.name for x in r["actions"]])

if __name__ == "__main__":
    main()
