import { describe, it, after, afterEach } from 'mocha';
import { expect } from 'chai';
import { createDriver, login, takeScreenshot, TEST_USER, BASE_URL, TIMEOUT } from './helpers.js';
import { By, until } from 'selenium-webdriver';

describe('Login Page Tests', function () {
  this.timeout(30000);
  let driver;

  after(async function () {
    if (driver) await driver.quit();
  });

  afterEach(async function () {
    if (this.currentTest.state === 'failed' && driver) {
      await takeScreenshot(driver, this.currentTest.title.replace(/\s+/g, '_'));
    }
  });

  it('should load the login page', async function () {
    driver = await createDriver();
    await driver.get(`${BASE_URL}/login`);
    await driver.wait(until.elementLocated(By.css('input[type="email"]')), TIMEOUT);

    const emailInput = await driver.findElement(By.css('input[type="email"]'));
    const passwordInput = await driver.findElement(By.css('input[type="password"]'));
    const submitButton = await driver.findElement(By.css('button[type="submit"]'));

    expect(await emailInput.isDisplayed()).to.be.true;
    expect(await passwordInput.isDisplayed()).to.be.true;
    expect(await submitButton.isDisplayed()).to.be.true;
  });

  it('should show validation errors for empty form submission', async function () {
    await driver.get(`${BASE_URL}/login`);
    await driver.wait(until.elementLocated(By.css('button[type="submit"]')), TIMEOUT);

    const submitButton = await driver.findElement(By.css('button[type="submit"]'));
    await submitButton.click();

    // Wait a moment for validation messages to appear
    await driver.sleep(1000);

    // Should still be on the login page
    const currentUrl = await driver.getCurrentUrl();
    expect(currentUrl).to.include('/login');
  });

  it('should show error for invalid credentials', async function () {
    await driver.get(`${BASE_URL}/login`);
    await driver.wait(until.elementLocated(By.css('input[type="email"]')), TIMEOUT);

    const emailInput = await driver.findElement(By.css('input[type="email"]'));
    const passwordInput = await driver.findElement(By.css('input[type="password"]'));

    await emailInput.clear();
    await emailInput.sendKeys('invalid@test.com');
    await passwordInput.clear();
    await passwordInput.sendKeys('wrongpassword');

    const submitButton = await driver.findElement(By.css('button[type="submit"]'));
    await submitButton.click();

    // Wait for error toast or message
    await driver.sleep(3000);

    // Should still be on login page (login failed)
    const currentUrl = await driver.getCurrentUrl();
    expect(currentUrl).to.include('/login');
  });

  it('should successfully log in with valid credentials', async function () {
    await login(driver, TEST_USER.email, TEST_USER.password);

    // Should redirect to dashboard
    const currentUrl = await driver.getCurrentUrl();
    expect(currentUrl).to.include('/dashboard');

    await takeScreenshot(driver, 'login_success');
  });
});
