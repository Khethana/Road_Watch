import fs from 'node:fs';
import path from 'node:path';

const summaryPath = process.env.GITHUB_STEP_SUMMARY;
const jobStatus = process.env.JOB_STATUS || 'unknown';
const eventName = process.env.GITHUB_EVENT_NAME || 'local';
const refName = process.env.GITHUB_REF_NAME || 'local';
const seleniumSkipped = process.env.SELENIUM_SKIPPED === 'true';

function readJson(relPath) {
  const fullPath = path.resolve(relPath);
  if (!fs.existsSync(fullPath)) return null;
  try {
    return JSON.parse(fs.readFileSync(fullPath, 'utf8'));
  } catch {
    return null;
  }
}

const lines = [];
lines.push('## Test Suite Summary');
lines.push('');
lines.push(`- **Trigger:** \`${eventName}\` on \`${refName}\``);
lines.push(`- **Job Result:** \`${jobStatus}\``);
lines.push('');

// 1. Selenium E2E Tests
lines.push('### 1. Selenium E2E Test Cases');
const selenium = readJson('tests/reports/selenium-report.json');
if (seleniumSkipped) {
  lines.push('> Skipped: `VITE_FIREBASE_*` repository secrets are not configured for this run.');
  lines.push('');
} else if (selenium?.stats) {
  const { suites, tests, passes, failures, pending, duration, passPercent } = selenium.stats;
  lines.push(`**Passed:** ${passes} / ${tests} (${passPercent}%) | **Failed:** ${failures} | **Pending:** ${pending} | **Suites:** ${suites} | **Duration:** ${(duration / 1000).toFixed(2)}s`);
  lines.push('');
  lines.push('| Suite | Test Case | Status | Duration |');
  lines.push('| --- | --- | --- | --- |');

  const failedDetails = [];
  for (const rootResult of selenium.results || []) {
    for (const suite of rootResult.suites || []) {
      for (const test of suite.tests || []) {
        const status = test.pass ? 'PASS' : test.pending ? 'SKIP' : 'FAIL';
        const dur = typeof test.duration === 'number' ? `${(test.duration / 1000).toFixed(2)}s` : '-';
        lines.push(`| ${suite.title} | ${test.title} | ${status} | ${dur} |`);
        if (test.fail && test.err?.message) {
          failedDetails.push(`- **${suite.title} — ${test.title}:** \`${test.err.message}\``);
        }
      }
    }
  }
  lines.push('');
  if (failedDetails.length > 0) {
    lines.push('**Failure Details:**');
    lines.push(...failedDetails);
    lines.push('');
  }
} else {
  lines.push('> No `tests/reports/selenium-report.json` was generated.');
  lines.push('');
}

// 2. k6 Load Test
lines.push('### 2. Load & Performance Test (k6)');
const k6 = readJson('tests/reports/k6-summary.json');
if (k6?.metrics) {
  const p95 = k6.metrics.http_req_duration?.['p(95)'];
  const avg = k6.metrics.http_req_duration?.avg;
  const failRate = k6.metrics.http_req_failed?.value;
  const reqCount = k6.metrics.http_reqs?.count ?? 'N/A';
  const checkPasses = k6.metrics.checks?.passes ?? 0;
  const checkFails = k6.metrics.checks?.fails ?? 0;
  const p95Text = typeof p95 === 'number' ? `${p95.toFixed(2)} ms` : 'N/A';
  const avgText = typeof avg === 'number' ? `${avg.toFixed(2)} ms` : 'N/A';
  const errText = typeof failRate === 'number' ? `${(failRate * 100).toFixed(2)}%` : 'N/A';

  lines.push('| Metric | Value |');
  lines.push('| --- | --- |');
  lines.push(`| Total Requests | ${reqCount} |`);
  lines.push(`| Checks | ${checkPasses} passed, ${checkFails} failed |`);
  lines.push(`| Avg Latency | ${avgText} |`);
  lines.push(`| P(95) Latency | ${p95Text} |`);
  lines.push(`| Error Rate | ${errText} |`);
  lines.push('');
} else {
  lines.push('> No `tests/reports/k6-summary.json` was generated.');
  lines.push('');
}

// 3. Security Audit
lines.push('### 3. Security Audit');
const security = readJson('tests/reports/security-report.json');
if (security) {
  const critical = security.critical ?? 0;
  const high = security.high ?? 0;
  lines.push('| Metric | Value |');
  lines.push('| --- | --- |');
  lines.push(`| Critical Vulnerabilities | ${critical} |`);
  lines.push(`| High Vulnerabilities | ${high} |`);
  lines.push(`| Scan Timestamp | ${security.timestamp || 'N/A'} |`);
  lines.push(`| Status | ${critical === 0 ? 'Passed' : 'Failed'} |`);
  lines.push('');
} else {
  lines.push('> No `tests/reports/security-report.json` was generated.');
  lines.push('');
}

lines.push('> Full HTML report (`tests/reports/index.html`), failure screenshots, and `vite.log` are uploaded in the **test-reports** artifact.');

const output = `${lines.join('\n')}\n`;
if (summaryPath) {
  fs.appendFileSync(summaryPath, output);
} else {
  process.stdout.write(output);
}
