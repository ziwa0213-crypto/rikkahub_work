"""Private bridge for routes._shared. Never expose an eval command in the tool schema."""
import atexit
import json
import os
from pathlib import Path
import subprocess

_child = None
failure = None


@atexit.register
def close():
    global _child
    if _child is None:
        return
    if _child.stdin:
        _child.stdin.close()
    try:
        _child.wait(timeout=1)
    except subprocess.TimeoutExpired:
        _child.kill()
        _child.wait()
    _child = None


def evaluate(lib, code):
    global _child, failure
    try:
        if _child is None:
            script = Path(__file__).resolve().parent.parent / "js" / "js_run.js"
            env = {"PATH": os.environ.get("PATH", ""), "LANG": "C.UTF-8"}
            _child = subprocess.Popen(
                ["node", "--max-old-space-size=256", str(script)],
                env=env, encoding="utf-8", stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            )
        _child.stdin.write(json.dumps({"lib": lib, "code": code}) + "\n")
        _child.stdin.flush()
        line = _child.stdout.readline()
        if not line:
            raise RuntimeError("Node engine stopped")
        reply = json.loads(line)
        if "result" in reply:
            return reply["result"]
        return json.dumps(reply, ensure_ascii=False)
    except FileNotFoundError:
        failure = "node 未安装，请在当前工作区安装 Node。"
    except (OSError, RuntimeError, ValueError) as exc:
        failure = "node: " + str(exc)
    return json.dumps({"error": failure}, ensure_ascii=False)
