import { Builder, By, until } from 'selenium-webdriver';
import chrome from 'selenium-webdriver/chrome.js';
import path from 'path';
import fs from 'fs';

const BASE_URL = 'http://localhost:5173/#';
const TIMEOUT = 15000;

// Test credentials — change these to match a real test account in your Firebase
const TEST_USER = {
  email: 'user@roadwatch.in',
  password: 'user@123'
};

const ADMIN_USER = {
  email: 'admin@roadwatch.in',
  password: 'admin@123'
};

/**
 * Creates a new Chrome WebDriver instance.
 */
async function createDriver() {
  const options = new chrome.Options();
  options.addArguments('--window-size=1280,900', '--no-sandbox', '--disable-dev-shm-usage');
  // Uncomment the next line to run headless (no browser window):
  // options.addArguments('--headless=new');

  const driver = await new Builder()
    .forBrowser('chrome')
    .setChromeOptions(options)
    .build();

  await driver.manage().setTimeouts({ implicit: TIMEOUT });
  return driver;
}

/**
 * Logs in with the given credentials.
 */
async function login(driver, email, password) {
  await driver.get(`${BASE_URL}/login`);
  await driver.wait(until.elementLocated(By.css('input[type="email"]')), TIMEOUT);

  const emailInput = await driver.findElement(By.css('input[type="email"]'));
  const passwordInput = await driver.findElement(By.css('input[type="password"]'));

  await emailInput.clear();
  await emailInput.sendKeys(email);
  await passwordInput.clear();
  await passwordInput.sendKeys(password);

  const submitButton = await driver.findElement(By.css('button[type="submit"]'));
  await submitButton.click();

  // Wait for navigation away from login page
  await driver.wait(async () => {
    const url = await driver.getCurrentUrl();
    return !url.includes('/login');
  }, TIMEOUT);
}

/**
 * Takes a screenshot and saves it to tests/reports/screenshots/.
 */
async function takeScreenshot(driver, testName) {
  const dir = path.resolve('tests/reports/screenshots');
  if (!fs.existsSync(dir)) {
    fs.mkdirSync(dir, { recursive: true });
  }

  const timestamp = new Date().toISOString().replace(/[:.]/g, '-');
  const filename = `${testName}_${timestamp}.png`;
  const filepath = path.join(dir, filename);

  const image = await driver.takeScreenshot();
  fs.writeFileSync(filepath, image, 'base64');
  console.log(`    📸 Screenshot saved: ${filepath}`);
  return filepath;
}

export {
  BASE_URL,
  TIMEOUT,
  TEST_USER,
  ADMIN_USER,
  createDriver,
  login,
  takeScreenshot
};
