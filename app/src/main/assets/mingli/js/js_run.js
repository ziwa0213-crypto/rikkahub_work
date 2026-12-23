// One process per invocation, one shared set of globals for the routes' multi-step calculations.
"use strict";
const fs = require("node:fs");
const vm = require("node:vm");
const { randomBytes } = require("node:crypto");
const readline = require("node:readline");
const libs = new Set([
  "astronomy-engine",
  "caelus-birth",
  "caelus-engine",
  "horoscope-engine",
  "iching-shifa-engine",
  "iztro-engine",
  "kaabalah-engine",
  "liuren-engine",
  "lunar-engine",
  "natalengine-engine",
  "node-jhora-engine",
  "qimen-engine",
  "taixuan-engine",
  "ziwei-nihai"
]);
const loaded = new Set();
const context = vm.createContext(Object.create(null), {
  codeGeneration: { strings: false, wasm: false },
  microtaskMode: "afterEvaluate"
});
function run(js) {
  return vm.runInContext(js, context, { timeout: 12000 });
}
run("globalThis.window=globalThis; globalThis.self=globalThis;");
function evaluate({ lib, code }) {
  if (!libs.has(lib) || typeof code !== "string") throw new Error("Invalid engine request");
  if (!loaded.has(lib)) {
    if (lib === "node-jhora-engine") {
      const bytes = fs.readFileSync(__dirname + "/de440s.bsp");
      const bsp = run("new Uint8Array(" + bytes.length + ")");
      bsp.set(bytes);
      context.__nodejhora_bsp = bsp;
    }
    run(fs.readFileSync(__dirname + "/" + lib + ".js", "utf8"));
    loaded.add(lib);
  }
  if (!code) return "loaded";
  // The I Ching engine uses browser crypto.getRandomValues. Inject bytes, not a host object.
  if (lib === "iching-shifa-engine") {
    const bytes = run("new Uint8Array(65536)");
    bytes.set(randomBytes(bytes.length));
    context.__entropy = bytes;
    run('globalThis.crypto = ((pool) => { let i = 0; return {getRandomValues(a) {' +
        'if (!ArrayBuffer.isView(a) || i + a.byteLength > pool.length) throw new Error("Random pool exhausted");' +
        'new Uint8Array(a.buffer, a.byteOffset, a.byteLength).set(pool.subarray(i, i + a.byteLength));' +
        'i += a.byteLength; return a; }}; })(__entropy); delete globalThis.__entropy;');
  }
  const result = run("{\n" + code + "\n}");
  return typeof result === "string" ? result : "null";
}
const lines = readline.createInterface({ input: process.stdin, terminal: false });
lines.on("line", line => {
  try {
    process.stdout.write(JSON.stringify({ result: evaluate(JSON.parse(line)) }) + "\n");
  } catch (error) {
    process.stdout.write(JSON.stringify({ error: String(error.message || "Engine failure") }) + "\n");
  }
});
