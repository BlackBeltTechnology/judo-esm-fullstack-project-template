// Fixture script: records every run in run.log (script, node and pnpm that run it), fails when a file
// fail-<script> exists, and writes dist/index.html for "build".
import { appendFileSync, existsSync, mkdirSync, writeFileSync } from 'node:fs';

const script = process.argv[2];
appendFileSync('run.log', `${script} node=${process.version} pnpm=${process.env.npm_execpath ?? ''}\n`);
if (existsSync(`fail-${script}`)) {
  console.error(`fixture: ${script} failed on request`);
  process.exit(1);
}
if (script === 'build') {
  mkdirSync('dist', { recursive: true });
  writeFileSync('dist/index.html', '<!doctype html><title>fixture frontend</title><h1>fixture-frontend-index</h1>\n');
}
