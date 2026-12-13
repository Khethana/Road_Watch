import { describe, it, after, afterEach } from 'mocha';
import { expect } from 'chai';
import { createDriver, login, takeScreenshot, TEST_USER, BASE_URL, TIMEOUT } from './helpers.js';
import { By, until } from 'selenium-webdriver';

describe('Report Submission Tests', function () {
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

  it('should navigate to the report submission page and render the form', async function () {
    driver = await createDriver();
    await login(driver, TEST_USER.email, TEST_USER.password);

    // Navigate to Report page
    await driver.get(`${BASE_URL}/report`);
    await driver.wait(until.elementLocated(By.css('form')), TIMEOUT);

    // Verify form elements exist
    const titleInput = await driver.findElement(By.css('input[name="title"]'));
    const descriptionInput = await driver.findElement(By.css('textarea[name="description"]'));
    const submitButton = await driver.findElement(By.xpath('//button[contains(text(), "Submit")]'));

    expect(await titleInput.isDisplayed()).to.be.true;
    expect(await descriptionInput.isDisplayed()).to.be.true;
    expect(await submitButton.isDisplayed()).to.be.true;

    await takeScreenshot(driver, 'report_form_loaded');
  });
});
