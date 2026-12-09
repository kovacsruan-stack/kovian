const targets = [
  ["KOVI AI", process.env.KOVI_URL ?? "http://localhost:3003/health"],
  ["KOVIAN Fitness", process.env.FITNESS_URL ?? "http://localhost:8081/actuator/health"],
  ["KOVIAN Finance", process.env.FINANCE_URL ?? "http://localhost:8082/actuator/health"]
];

let failed = false;
for (const [name, url] of targets) {
  try {
    const response = await fetch(url, { signal: AbortSignal.timeout(5000) });
    const body = await response.text();
    if (!response.ok) {
      failed = true;
      console.error(`[FAIL] ${name}: HTTP ${response.status} ${body.slice(0, 300)}`);
      continue;
    }
    console.log(`[OK] ${name}: HTTP ${response.status}`);
  } catch (error) {
    failed = true;
    console.error(`[FAIL] ${name}: ${error instanceof Error ? error.message : String(error)}`);
  }
}

if (failed) process.exit(1);
