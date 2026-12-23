"""Line-oriented CLI for the workspace Python process (one chart per process)."""
import argparse
import contextlib
import json
import os
import sys

MAX_INPUT = 65536


def run():
    parser = argparse.ArgumentParser(add_help=False, allow_abbrev=False)
    parser.add_argument("system")
    source = parser.add_mutually_exclusive_group()
    source.add_argument("--params-json", default="{}")
    source.add_argument("--params-file")
    try:
        args = parser.parse_args()
    except SystemExit as exc:
        raise ValueError("invalid arguments") from exc
    data = args.params_json
    if args.params_file == "-":
        data = sys.stdin.read(MAX_INPUT + 1)
    elif args.params_file:
        with open(args.params_file, encoding="utf-8") as fp:
            data = fp.read(MAX_INPUT + 1)
    if len(data) > MAX_INPUT:
        raise ValueError("params too large")
    params = json.loads(data)
    if not isinstance(params, dict):
        raise ValueError("params must be a JSON object")
    # The upstream routes interpolate these fields as JS numeric/single-quoted literals.
    for key, value in params.items():
        if value is None:
            continue
        if key.split("_")[-1] in ("year", "month", "day", "hour", "minute"):
            if type(value) is not int:
                raise ValueError(key + " must be an integer")
        if key == "gender" and value not in ("男", "女", "male", "female", 0, 1, 2):
            raise ValueError("invalid gender")
    from mingli_router import mingli_run
    import mingli_node
    result = json.loads(mingli_run(args.system, params))
    if mingli_node.failure:
        return {"error": mingli_node.failure}
    if isinstance(result, dict):
        result.pop("traceback", None)
    return result


if __name__ == "__main__":
    # Redirect even native libraries writing to fd 1. Keep a private handle for the result.
    sys.stdout.flush()
    out = os.fdopen(os.dup(1), "w", encoding="utf-8")
    os.dup2(2, 1)
    try:
        with contextlib.redirect_stdout(sys.stderr):
            output = json.dumps(run(), ensure_ascii=False, allow_nan=False, separators=(",", ":"))
    except SystemExit:
        output = '{"error":"Missing dependency data. Run install-mingli.sh"}'
    except Exception as exc:
        output = json.dumps({"error": str(exc)}, ensure_ascii=False)
    print(output, file=out, flush=True)
