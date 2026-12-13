import { describe, it, after, afterEach } from 'mocha';
import { expect } from 'chai';
import { createDriver, login, takeScreenshot, TEST_USER, BASE_URL, TIMEOUT } from './helpers.js';
import { By, until } from 'selenium-webdriver';

describe('Dashboard Tests', function () {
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

  it('should load dashboard and display map and reports after login', async function () {
    driver = await createDriver();
    await login(driver, TEST_USER.email, TEST_USER.password);

    await driver.get(`${BASE_URL}/dashboard`);
    
    // Wait for map container (using leaflet class as indicator)
    await driver.wait(until.elementLocated(By.className('leaflet-container')), TIMEOUT);
    
    const mapContainer = await driver.findElement(By.className('leaflet-container'));
    expect(await mapContainer.isDisplayed()).to.be.true;

    // Check if at least one report card or empty state is loaded
    await driver.wait(async () => {
      const cards = await driver.findElements(By.xpath('//div[contains(@class, "rounded-xl") and contains(@class, "border")]'));
      const emptyState = await driver.findElements(By.xpath('//h3[contains(text(), "No reports found")]'));
      return cards.length > 0 || emptyState.length > 0;
    }, TIMEOUT);

    await takeScreenshot(driver, 'dashboard_loaded');
  });
});
