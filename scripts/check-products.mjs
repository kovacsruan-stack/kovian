import { spawnSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { resolve } from 'node:path';

const products = [
  'products/kovian-gestao',
  'products/kovian-os',
  'products/kovian-crm',
  'products/kovian-agenda',
  'products/kovian-marketing',
  'products/kovian-academy',
  'products/kovian-store',
  'products/kovian-people',
  'products/kovian-analytics',
  'products/kovian-business',
  'products/kovian-marketplace',
  'products/kovi-codex',
  'products/kovian-social-media',
];

let failed = 0;
for (const product of products) {
  const dir = resolve(product);
  if (!existsSync(resolve(dir, 'package.json'))) {
    console.error('SKIP missing package.json:', product);
    failed++;
    continue;
  }
  console.log('\n▶ Checking', product);
  const result = spawnSync('npm', ['run', 'check'], { cwd: dir, stdio: 'inherit', shell: process.platform === 'win32' });
  if (result.status !== 0) {
    failed++;
    console.error('✗ Failed:', product);
  } else {
    console.log('✓ Passed:', product);
  }
}
console.log(`\nProduct checks: ${products.length - failed}/${products.length} passed`);
process.exitCode = failed ? 1 : 0;
