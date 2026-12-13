import { exec } from 'child_process';
import fs from 'fs';
import path from 'path';

console.log('🛡️ Starting Security & Vulnerability Scan...');

exec('npm audit --json', (error, stdout, stderr) => {
  try {
    const auditData = JSON.parse(stdout);
    
    let highCount = 0;
    let criticalCount = 0;

    if (auditData.metadata && auditData.metadata.vulnerabilities) {
      highCount = auditData.metadata.vulnerabilities.high || 0;
      criticalCount = auditData.metadata.vulnerabilities.critical || 0;
    }

    console.log(`\n📊 Scan Results:`);
    console.log(`- High Vulnerabilities: ${highCount}`);
    console.log(`- Critical Vulnerabilities: ${criticalCount}\n`);

    const reportPath = path.resolve('tests/reports/security-report.json');
    fs.mkdirSync(path.dirname(reportPath), { recursive: true });
    
    const summary = {
      timestamp: new Date().toISOString(),
      high: highCount,
      critical: criticalCount,
      details: auditData.advisories || auditData.vulnerabilities || {}
    };

    fs.writeFileSync(reportPath, JSON.stringify(summary, null, 2));
    console.log(`✅ Security report saved to: ${reportPath}`);

    // If there are critical vulnerabilities, fail the CI pipeline (exit 1)
    if (criticalCount > 0) {
      console.error('❌ CRITICAL vulnerabilities found. Please run `npm audit fix`.');
      process.exit(1);
    } else {
      console.log('✅ No critical vulnerabilities found. Code is secure.');
      process.exit(0);
    }
  } catch (err) {
    console.error('Error parsing npm audit output:', err.message);
    // npm audit returns non-zero exit code if vulnerabilities are found,
    // which causes the error object to be populated. We still parse stdout.
    process.exit(1);
  }
});
