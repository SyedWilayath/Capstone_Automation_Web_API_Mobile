package web.pages;

import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.ConfigReader;
import utils.LoggerUtils;

import java.time.Duration;
import java.util.List;

/**
 * Page Object for MakeMyTrip Fare Selection & Booking Review Page.
 * Selects FlexiFly/Zero Cancellation/Free Date Change plan via radio button,
 * handles price-increase popup, and captures Navigation Timing API load time.
 */
public class MakeMyTripBookingPage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Logger logger = LoggerUtils.getLogger(getClass());

    // Locators
    private final By travelPlansLoc = By.id("TRAVEL_PLANS");
    private final By unsureBannerLoc = By.cssSelector("div#TRAVEL_PLANS div.unsureBanner");
    private final By continueBookingBtn = By.xpath("//button[normalize-space()='CONTINUE']");
    private final By priceIncreasePopup = By.cssSelector("div.fareChangeModal, div[data-testid='fare-change-popup']");
    private final By priceIncreaseAmount = By
            .cssSelector("div.fareChangeModal span.fareDiff, span[data-testid='fare-diff']");
    private final By priceIncreaseContinueBtn = By
            .xpath("//div[contains(@class,'fareChangeModal')]//button[contains(text(),'Continue')]");

    // Contact details form locators (Mobile No / Email inputs live under
    // div#contactDetails)
    private final By contactFormLoc = By.cssSelector("div#contactDetails[data-testid='contact-form']");
    private final By mobileInputLoc = By.cssSelector("div#contactDetails input[placeholder='Mobile No']");
    private final By emailInputLoc = By.cssSelector("div#contactDetails input[placeholder='Email']");

    // GST checkbox locator
    private final By gstCheckboxLoc = By.cssSelector("div.checkboxWithLblWpr[data-cy='dt_cb_input_gst_info'] input[type='checkbox']");
    private final By gstCheckboxLabelLoc = By.cssSelector("div.checkboxWithLblWpr[data-cy='dt_cb_input_gst_info'] label, div.checkboxWithLblWpr[data-cy='dt_cb_input_gst_info'] p[data-cy='dt_cb_label_gst_info']");

    // Traveler details form locators (for first adult)
    private final By travellerFormLoc = By.cssSelector("div.adultItemRow.appendBottom15");
    private final By firstMiddleNameInputLoc = By.cssSelector("input[placeholder='First & Middle Name']");
    private final By lastNameInputLoc = By.cssSelector("input[placeholder='Last Name']");
    private final By genderMaleRadioLoc = By.cssSelector("input[type='radio'][value='MALE']");
    private final By genderFemaleRadioLoc = By.cssSelector("input[type='radio'][value='FEMALE']");
    private final By dobDayDropdownLoc = By.xpath("//div[contains(@class,'selectInner')][.//div[contains(text(),'Date of birth')]]//div[contains(@class,'dropdown__single-value')][1]");
    private final By dobMonthDropdownLoc = By.xpath("//div[contains(@class,'selectInner')][.//div[contains(text(),'Date of birth')]]//div[contains(@class,'dropdown__single-value')][2]");
    private final By dobYearDropdownLoc = By.xpath("//div[contains(@class,'selectInner')][.//div[contains(text(),'Date of birth')]]//div[contains(@class,'dropdown__single-value')][3]");

    // Passenger details page Continue button
    private final By passengerDetailsContinueBtn = By.cssSelector("button.lato-black.button.buttonPrimary.extraPadBtn.fontSize16[data-cy]");

    public MakeMyTripBookingPage(WebDriver driver) {
        this.driver = driver;
        int timeout = Integer.parseInt(ConfigReader.get("baseTimeout", "30"));
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeout));
    }

    /**
     * Selects a travel plan by clicking the radio button inside the matching
     * div.unsureBanner within div#TRAVEL_PLANS.
     *
     * DOM structure:
     * div#TRAVEL_PLANS > div.unsureBanner[id="0"] >
     * span[data-test='component-checkbox'] > input[type='radio']
     *
     * @param planName e.g. "FlexiFly", "Zero Cancellation", "Free Date Change"
     * @return the selected plan's display price (e.g. "₹ 3,417"), or "N/A" if not
     *         found
     */
    public String selectXpressFlexPlan(String planName) {
        WebElement travelPlans = wait.until(ExpectedConditions.visibilityOfElementLocated(travelPlansLoc));
        scrollIntoView(travelPlans);

        List<WebElement> banners = driver.findElements(unsureBannerLoc);
        for (WebElement banner : banners) {
            String text = banner.getText().toLowerCase();
            if (text.contains(planName.toLowerCase())) {
                // Scroll the matched banner into view before clicking its radio
                scrollIntoView(banner);
                // Click the radio input inside this banner
                WebElement radio = banner.findElement(By.cssSelector("input[type='radio']"));
                scrollIntoView(radio);
                radio.click();

                // Capture the plan price from the right-side price section
                String price = "N/A";
                try {
                    WebElement priceBlock = banner.findElement(By.cssSelector(".unsureBannerRight"));
                    price = priceBlock.getText().replace("Price", "").trim();
                } catch (NoSuchElementException e) {
                    logger.warn("Could not find price block in banner for '{}'", planName);
                }
                logger.info("Selected travel plan: {}, price: {}", planName, price);
                return price;
            }
        }
        logger.warn("Travel plan '{}' not found in TRAVEL_PLANS banners.", planName);
        return "N/A";
    }

    /** Scrolls an element into the visible viewport using JavaScript. */
    private void scrollIntoView(WebElement element) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView({block: 'center', behavior: 'smooth'});", element);
    }

    /**
     * Clicks CONTINUE and handles any price increase notification popup.
     *
     * @param basePlanPrice the price of the selected plan as shown on the page
     *                      (e.g. "₹ 3,417")
     * @return the price increase amount if a popup appeared, or "0" otherwise
     */
    public String clickBookFlightAndHandlePriceIncrease(String basePlanPrice) {
        logger.info("Selected plan base price: {}", basePlanPrice);
        wait.until(ExpectedConditions.elementToBeClickable(continueBookingBtn)).click();
        logger.info("Clicked CONTINUE button.");

        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(priceIncreasePopup));
            List<WebElement> diffEls = driver.findElements(priceIncreaseAmount);
            String diffAmount = diffEls.isEmpty() ? "Unknown" : diffEls.get(0).getText().trim();
            logger.warn("Price increase popup detected! Increase amount: {}", diffAmount);

            List<WebElement> proceedBtns = driver.findElements(priceIncreaseContinueBtn);
            if (!proceedBtns.isEmpty()) {
                proceedBtns.get(0).click();
            }
            return diffAmount;
        } catch (TimeoutException e) {
            logger.info("No price increase popup appeared.");
            return "0";
        }
    }

    /**
     * Fills in the Contact Details form (Mobile No & Email) shown on the booking
     * review page.
     * The country-code dropdown defaults to India(91); only the mobile and email
     * inputs
     * are filled here. Values are read from config (mmt.mobile / mmt.email).
     */
    public void enterContactDetails() {
        logger.info("Waiting for contact details form to become visible...");
        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(contactFormLoc));
        } catch (TimeoutException e) {
            logger.error("Contact details form (div#contactDetails) did not appear. "
                    + "Current URL: {} | Title: {}", driver.getCurrentUrl(), driver.getTitle());
            throw new NoSuchElementException(
                    "Contact details form not found. Ensure the booking review page has loaded.", e);
        }
        // Scroll the whole form into view so its child inputs are within the viewport.
        scrollIntoView(driver.findElement(contactFormLoc));

        String mobile = ConfigReader.get("mmt.mobile", "9876543210");
        String email = ConfigReader.get("mmt.email", "testuser@example.com");

        WebElement mobileInput = wait.until(ExpectedConditions.elementToBeClickable(mobileInputLoc));
        scrollIntoView(mobileInput);
        mobileInput.clear();
        mobileInput.sendKeys(mobile);

        WebElement emailInput = wait.until(ExpectedConditions.elementToBeClickable(emailInputLoc));
        scrollIntoView(emailInput);
        emailInput.clear();
        emailInput.sendKeys(email);

        logger.info("Entered contact details: mobile={}, email={}", mobile, email);
    }

    /**
     * Ticks the GST checkbox "Confirm and save billing details to your profile".
     * Uses the label click fallback if the raw checkbox is not directly clickable.
     */
    public void selectGstCheckbox() {
        logger.info("Selecting GST checkbox...");
        try {
            WebElement checkbox = wait.until(ExpectedConditions.elementToBeClickable(gstCheckboxLoc));
            scrollIntoView(checkbox);
            if (!checkbox.isSelected()) {
                checkbox.click();
            }
        } catch (Exception e) {
            // Fallback: click the label/span which toggles the checkbox
            logger.warn("Direct checkbox click failed, trying label click: {}", e.getMessage());
            WebElement label = wait.until(ExpectedConditions.elementToBeClickable(gstCheckboxLabelLoc));
            scrollIntoView(label);
            label.click();
        }
        logger.info("GST checkbox selected.");
    }

    /**
     * Fills the first adult's traveller details: First & Middle Name, Last Name,
     * Gender (MALE/FEMALE), and Date of Birth (day/month/year).
     * Values are read from config (mmt.traveller.*).
     */
    public void enterTravellerDetails() {
        logger.info("Waiting for traveller details form...");
        wait.until(ExpectedConditions.visibilityOfElementLocated(travellerFormLoc));
        scrollIntoView(driver.findElement(travellerFormLoc));

        String firstName = ConfigReader.get("mmt.traveller.firstName", "John");
        String lastName = ConfigReader.get("mmt.traveller.lastName", "Doe");
        String gender = ConfigReader.get("mmt.traveller.gender", "MALE").toUpperCase();
        String dobDay = ConfigReader.get("mmt.traveller.dob.day", "01");
        String dobMonth = ConfigReader.get("mmt.traveller.dob.month", "Jan");
        String dobYear = ConfigReader.get("mmt.traveller.dob.year", "2000");

        // First & Middle Name
        WebElement firstInput = wait.until(ExpectedConditions.elementToBeClickable(firstMiddleNameInputLoc));
        scrollIntoView(firstInput);
        firstInput.clear();
        firstInput.sendKeys(firstName);

        // Last Name
        WebElement lastInput = wait.until(ExpectedConditions.elementToBeClickable(lastNameInputLoc));
        scrollIntoView(lastInput);
        lastInput.clear();
        lastInput.sendKeys(lastName);

        // Gender
        By genderRadio = "FEMALE".equals(gender) ? genderFemaleRadioLoc : genderMaleRadioLoc;
        WebElement genderRadioEl = wait.until(ExpectedConditions.elementToBeClickable(genderRadio));
        scrollIntoView(genderRadioEl);
        genderRadioEl.click();

        // Date of Birth - using React Select dropdowns
        selectReactDropdown(dobDayDropdownLoc, dobDay);
        selectReactDropdown(dobMonthDropdownLoc, dobMonth);
        selectReactDropdown(dobYearDropdownLoc, dobYear);

        logger.info("Entered traveller details: {} {}, Gender: {}, DOB: {}-{}-{}",
                firstName, lastName, gender, dobDay, dobMonth, dobYear);
    }

    /**
     * Helper to select a value in a React Select dropdown by clicking the control
     * and then choosing the option with matching text.
     */
    private void selectReactDropdown(By dropdownControlLoc, String value) {
        WebElement control = wait.until(ExpectedConditions.elementToBeClickable(dropdownControlLoc));
        scrollIntoView(control);
        control.click();
        // Wait for the dropdown menu to appear and click the matching option
        By optionLoc = By.xpath("//div[contains(@class,'dropdown__menu')]//div[contains(@class,'dropdown__option') and normalize-space()='" + value + "']");
        WebElement option = wait.until(ExpectedConditions.elementToBeClickable(optionLoc));
        option.click();
    }

    /**
     * Clicks the Continue button on the passenger details page after entering
     * traveler details and GST checkbox.
     */
    public void clickPassengerDetailsContinue() {
        logger.info("Clicking Continue button on passenger details page...");
        WebElement continueBtn = wait.until(ExpectedConditions.elementToBeClickable(passengerDetailsContinueBtn));
        scrollIntoView(continueBtn);
        continueBtn.click();
        logger.info("Clicked Continue on passenger details page.");
    }

    /**
     * Captures the booking page load time in ms using JavaScript Navigation Timing
     * API.
     */
    public long capturePageLoadTimeMs() {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        Object loadTime = js.executeScript(
                "var t = window.performance.timing;" +
                        "return (t.loadEventEnd > 0) ? (t.loadEventEnd - t.navigationStart) : (Date.now() - t.navigationStart);");
        long ms = loadTime instanceof Number ? ((Number) loadTime).longValue() : 0L;
        logger.info("Booking Page Load Time (Navigation Timing API): {} ms", ms);
        return ms;
    }
}
