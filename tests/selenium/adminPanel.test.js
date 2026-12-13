import { describe, it, after, afterEach } from 'mocha';
import { expect } from 'chai';
import { createDriver, login, takeScreenshot, ADMIN_USER, BASE_URL, TIMEOUT } from './helpers.js';
import { By, until } from 'selenium-webdriver';

describe('Admin Panel Tests', function () {
  this.timeout(45000);
  let driver;

  after(async function () {
    if (driver) await driver.quit();
  });

  afterEach(async function () {
    if (this.currentTest.state === 'failed' && driver) {
      await takeScreenshot(driver, this.currentTest.title.replace(/\s+/g, '_'));
    }
  });

  it('should load admin panel for admin users', async function () {
    driver = await createDriver();
    
    // Login as Admin
    await login(driver, ADMIN_USER.email, ADMIN_USER.password);

    await driver.get(`${BASE_URL}/admin`);
    
    // Wait for Admin Panel heading
    const headingLocator = By.xpath('//h1[contains(text(), "Admin Control Panel")]');
    await driver.wait(until.elementLocated(headingLocator), TIMEOUT);
    
    const heading = await driver.findElement(headingLocator);
    expect(await heading.isDisplayed()).to.be.true;

    // Verify the table or empty state exists
    await driver.wait(async () => {
      const tableRows = await driver.findElements(By.css('tbody tr'));
      const emptyState = await driver.findElements(By.xpath('//h3[contains(text(), "No reports found")]'));
      return tableRows.length > 0 || emptyState.length > 0;
    }, TIMEOUT);

    await takeScreenshot(driver, 'admin_panel_loaded');
  });
});
