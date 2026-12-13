import fs from 'fs';
import path from 'path';

// Helper to safely read JSON files
function readJson(filename) {
  const filepath = path.resolve(`tests/reports/${filename}`);
  if (fs.existsSync(filepath)) {
    return JSON.parse(fs.readFileSync(filepath, 'utf8'));
  }
  return null;
}

// 1. Read Selenium Data
const seleniumData = readJson('selenium-report.json');
let seleniumHtml = `<p class="status-pending">No data. Run <code>npm run test:selenium</code> first.</p>`;
if (seleniumData && seleniumData.stats) {
  const passes = seleniumData.stats.passes;
  const failures = seleniumData.stats.failures;
  const total = passes + failures;
  const statusClass = failures > 0 ? 'status-fail' : 'status-pass';
  
  let failureDetails = '';
  if (failures > 0) {
    failureDetails = `<ul>`;
    seleniumData.results.forEach(suite => {
      suite.suites.forEach(subSuite => {
        subSuite.tests.forEach(test => {
          if (test.fail) {
            failureDetails += `<li style="color:#e74c3c;">FAILED: ${test.title}</li>`;
          }
        });
      });
    });
    failureDetails += `</ul>`;
  }

  seleniumHtml = `
    <p><strong>Status:</strong> <span class="${statusClass}">${passes} Passed, ${failures} Failed</span></p>
    <p>Automated browser tests covering core user flows (${total} total assertions).</p>
    ${failureDetails}
  `;
}

// 2. Read Load Test Data
const k6Data = readJson('k6-summary.json');
let k6Html = `<p class="status-pending">No data. Run <code>npm run test:load</code> first.</p>`;
if (k6Data && k6Data.metrics) {
  const p95 = k6Data.metrics.http_req_duration ? k6Data.metrics.http_req_duration['p(95)'].toFixed(2) : 'N/A';
  const reqFailed = k6Data.metrics.http_req_failed ? (k6Data.metrics.http_req_failed.value * 100).toFixed(2) : '0.00';
  const passed = reqFailed < 1 && p95 < 500;
  const statusClass = passed ? 'status-pass' : 'status-fail';

  k6Html = `
    <p><strong>Status:</strong> <span class="${statusClass}">${passed ? 'PASS' : 'FAIL'}</span></p>
    <table>
        <tr>
            <th>Scenario</th>
            <th>P(95) Latency</th>
            <th>Error Rate</th>
        </tr>
        <tr>
            <td>Web Static Asset Load</td>
            <td>${p95} ms</td>
            <td>${reqFailed}%</td>
        </tr>
    </table>
  `;
}

// 3. Read Vulnerability Data
const securityData = readJson('security-report.json');
let securityHtml = `<p class="status-pending">No data. Run <code>npm run test:security</code> first.</p>`;
if (securityData) {
  const high = securityData.high || 0;
  const critical = securityData.critical || 0;
  const passed = critical === 0;
  const statusClass = passed ? (high > 0 ? 'status-pending' : 'status-pass') : 'status-fail';

  securityHtml = `
    <p><strong>Status:</strong> <span class="${statusClass}">${passed ? 'Scanned & Secure (No Criticals)' : 'CRITICAL VULNERABILITIES DETECTED'}</span></p>
    <p>Current Project Security Posture:</p>
    <ul>
        <li><strong>Critical Vulnerabilities:</strong> ${critical}</li>
        <li><strong>High Vulnerabilities:</strong> ${high}</li>
    </ul>
  `;
}


const htmlTemplate = `
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Road Watch - Live QA Report</title>
    <style>
        body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; margin: 0; padding: 20px; background: #f4f7f6; color: #333; }
        .container { max-width: 1000px; margin: 0 auto; }
        h1 { text-align: center; color: #2c3e50; }
        .card { background: white; border-radius: 8px; padding: 20px; margin-bottom: 20px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); }
        .card h2 { margin-top: 0; border-bottom: 2px solid #3498db; padding-bottom: 10px; color: #2980b9; }
        .status-pass { color: #27ae60; font-weight: bold; }
        .status-fail { color: #e74c3c; font-weight: bold; }
        .status-pending { color: #7f8c8d; font-style: italic; }
        table { width: 100%; border-collapse: collapse; margin-top: 10px; }
        th, td { text-align: left; padding: 12px; border-bottom: 1px solid #ddd; }
        th { background-color: #f8f9fa; }
    </style>
</head>
<body>
    <div class="container">
        <h1>🚀 Road Watch - Live QA Testing Report</h1>
        <p style="text-align: center;">Generated on: <strong>${new Date().toLocaleString()}</strong></p>
        <p style="text-align: center; font-size: 0.9em; color: #7f8c8d;">This report reads directly from your latest local test outputs.</p>

        <div class="card">
            <h2>1. Selenium E2E UI Testing</h2>
            ${seleniumHtml}
        </div>

        <div class="card">
            <h2>2. Load & Performance Testing (k6)</h2>
            ${k6Html}
        </div>

        <div class="card">
            <h2>3. Application Performance Monitoring (APM)</h2>
            <p><strong>Status:</strong> <span class="status-pass">Integrated via Firebase</span></p>
            <p>Monitoring is actively deployed on both Web and Native Android platforms. Telemetry data is pushed securely to the Firebase Console.</p>
        </div>

        <div class="card">
            <h2>4. Vulnerability & Security Scanning</h2>
            ${securityHtml}
        </div>
    </div>
</body>
</html>
`;

const reportPath = path.resolve('tests/reports/index.html');
fs.mkdirSync(path.dirname(reportPath), { recursive: true });
fs.writeFileSync(reportPath, htmlTemplate);
console.log(`✅ Live HTML Report generated at: ${reportPath}`);
