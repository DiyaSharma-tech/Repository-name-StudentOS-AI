const base = (process.argv[2] || "http://localhost:8081").replace(/\/$/, "");
const total = Math.max(1, Number(process.argv[3] || 100));
const concurrency = Math.max(1, Number(process.argv[4] || 10));
const timings = [];
let next = 0;
let failures = 0;

async function worker() {
  while (true) {
    const index = next++;
    if (index >= total) return;
    const started = performance.now();
    try {
      const response = await fetch(base + "/actuator/health");
      if (!response.ok) failures++;
      await response.arrayBuffer();
    } catch {
      failures++;
    }
    timings.push(performance.now() - started);
  }
}

await Promise.all(Array.from({ length: Math.min(concurrency, total) }, worker));
timings.sort((a, b) => a - b);
const percentile = (p) => timings[Math.min(timings.length - 1, Math.ceil(timings.length * p) - 1)];
const result = { total, concurrency, failures, p50Ms: Math.round(percentile(0.5)), p95Ms: Math.round(percentile(0.95)), maxMs: Math.round(timings.at(-1)) };
console.log(JSON.stringify(result));
if (failures) process.exitCode = 1;
