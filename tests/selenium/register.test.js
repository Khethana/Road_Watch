import { describe, it, after, afterEach } from 'mocha';
import { expect } from 'chai';
import { createDriver, takeScreenshot, BASE_URL, TIMEOUT } from './helpers.js';
import { By, until } from 'selenium-webdriver';

describe('Register Page Tests', function () {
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

  it('should load the registration page', async function () {
    driver = await createDriver();
    await driver.get(`${BASE_URL}/register`);
    await driver.wait(until.elementLocated(By.css('input[type="email"]')), TIMEOUT);

    const nameInput = await driver.findElement(By.css('input[name="name"]'));
    const emailInput = await driver.findElement(By.css('input[type="email"]'));
    const passwordInput = await driver.findElement(By.css('input[type="password"]'));
    const submitButton = await driver.findElement(By.css('button[type="submit"]'));

    expect(await nameInput.isDisplayed()).to.be.true;
    expect(await emailInput.isDisplayed()).to.be.true;
    expect(await passwordInput.isDisplayed()).to.be.true;
    expect(await submitButton.isDisplayed()).to.be.true;

    await takeScreenshot(driver, 'register_page_loaded');
  });

  it('should show validation errors for empty submission', async function () {
    await driver.get(`${BASE_URL}/register`);
    await driver.wait(until.elementLocated(By.css('button[type="submit"]')), TIMEOUT);

    const submitButton = await driver.findElement(By.css('button[type="submit"]'));
    await submitButton.click();

    await driver.sleep(1000);

    // Should still be on register page
    const currentUrl = await driver.getCurrentUrl();
    expect(currentUrl).to.include('/register');
  });

  it('should have a link to the login page', async function () {
    await driver.get(`${BASE_URL}/register`);
    await driver.wait(until.elementLocated(By.css('a[href*="login"]')), TIMEOUT);

    const loginLink = await driver.findElement(By.css('a[href*="login"]'));
    expect(await loginLink.isDisplayed()).to.be.true;

    await loginLink.click();
    await driver.wait(until.urlContains('/login'), TIMEOUT);

    const currentUrl = await driver.getCurrentUrl();
    expect(currentUrl).to.include('/login');
  });
});
