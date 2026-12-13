import fs from 'node:fs';
import path from 'node:path';

const summaryPath = process.env.GITHUB_STEP_SUMMARY;
const jobStatus = process.env.JOB_STATUS || 'unknown';
const eventName = process.env.GITHUB_EVENT_NAME || 'local';
const refName = process.env.GITHUB_REF_NAME || 'local';

const steps = [
  ['Install dependencies (`npm ci`)', process.env.INSTALL_OUTCOME || 'unknown'],
  ['ESLint (`npm run lint`)', process.env.LINT_OUTCOME || 'unknown'],
  ['Typecheck & Build (`npm run build`)', process.env.BUILD_OUTCOME || 'unknown'],
  ['Security Audit (`npm run test:security`)', process.env.SECURITY_OUTCOME || 'unknown'],
];

function getDistStats(dir) {
  if (!fs.existsSync(dir)) return null;
  let files = 0;
  let bytes = 0;
  function walk(current) {
    for (const entry of fs.readdirSync(current, { withFileTypes: true })) {
      const full = path.join(current, entry.name);
      if (entry.isDirectory()) walk(full);
      else {
        files++;
        bytes += fs.statSync(full).size;
      }
    }
  }
  walk(dir);
  return { files, kb: (bytes / 1024).toFixed(1) };
}

const lines = [];
lines.push('## CI Pipeline Summary');
lines.push('');
lines.push(`- **Trigger:** \`${eventName}\` on \`${refName}\``);
lines.push(`- **Overall Result:** \`${jobStatus}\``);
lines.push('');
lines.push('| Check | Outcome |');
lines.push('| --- | --- |');
for (const [label, outcome] of steps) {
  lines.push(`| ${label} | \`${outcome}\` |`);
}
lines.push('');

const distStats = getDistStats(path.resolve('dist'));
if (distStats) {
  lines.push(`**Build Output:** \`dist/\` generated (${distStats.files} files, ${distStats.kb} KB total).`);
  lines.push('');
}

const securityPath = path.resolve('tests/reports/security-report.json');
if (fs.existsSync(securityPath)) {
  try {
    const sec = JSON.parse(fs.readFileSync(securityPath, 'utf8'));
    lines.push('### Security Audit');
    lines.push('| Metric | Value |');
    lines.push('| --- | --- |');
    lines.push(`| Critical Vulnerabilities | ${sec.critical ?? 0} |`);
    lines.push(`| High Vulnerabilities | ${sec.high ?? 0} |`);
    lines.push(`| Scan Timestamp | ${sec.timestamp || 'N/A'} |`);
    lines.push(`| Status | ${(sec.critical ?? 0) === 0 ? 'Passed' : 'Failed'} |`);
    lines.push('');
  } catch {
    // Ignore malformed report
  }
}

const output = `${lines.join('\n')}\n`;
if (summaryPath) {
  fs.appendFileSync(summaryPath, output);
} else {
  process.stdout.write(output);
}
