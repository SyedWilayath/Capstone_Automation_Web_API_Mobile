package web.pages;

import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.ConfigReader;
import utils.LoggerUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Page Object for MakeMyTrip Home Page (Flight Search).
 * Uses explicit WebDriverWait (no Thread.sleep) and Navigation Timing API for
 * page load time.
 */
public class MakeMyTripHomePage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Logger logger = LoggerUtils.getLogger(getClass());

    // Locators - Updated based on actual MakeMyTrip DOM structure
    private final By loginPopupCloseBtn = By
            .cssSelector("span[data-cy='closeModal'], .commonModal__close, button[aria-label='Close']");
    // From/To "button" labels (role=button) that open the city autosuggest dropdown
    private final By fromCityField = By.cssSelector("label[for='fromCity']");
    private final By toCityField = By.cssSelector("label[for='toCity']");
    // Typeable react-autosuggest inputs (placeholder From / To) shown after opening
    // the button
    private final By toCityInput = By.cssSelector("input.react-autosuggest__input[placeholder='To']");
    // Suggestions list - exact DOM structure from react-autosuggest
    private final By citySuggestions = By.cssSelector("ul.react-autosuggest__suggestions-list li[role='option']");
    // Top match in the open listbox (the first li[role='option'])
    // Date widgets - departure/return inputs inside .flt_fsw_inputBox.dates (label opens the DayPicker range calendar)
    private final By departureField = By.cssSelector("label[for='departure'], p[aria-label='Departure']");
    private final By returnField = By.cssSelector("label[for='return'], p[aria-label='Return']");
    private final By nextMonthBtn = By.cssSelector("span[aria-label='Next Month'], button[aria-label='Next Month']");
    private final By dayPicker = By.cssSelector("div.DayPicker");
    private final By regularFareOption = By.xpath(
            "//div[contains(@class,'fareCardItem')]//div[normalize-space(text())='Regular']");
    private final By travellersField = By.cssSelector("label[for='travellers'], p[aria-label='Travellers']");
    // NEXT button inside the travellers widget (data-cy 'travellerApplyBtn' advances to cabin class)
    private final By applyTravellersBtn = By.cssSelector("button[data-cy='travellerApplyBtn']");
    // Cabin class view (div.fltTravellers.cabinClassOnly) shown after clicking NEXT
    private final By cabinClassOnly = By.cssSelector("div.fltTravellers.cabinClassOnly");
    // DONE button inside the cabin class view
    private final By cabinClassDoneBtn = By.cssSelector("button[data-cy='cabinClassDoneBtn']");
    // Main Search button on the flight search form (supports <button class="primaryBtn font24 latoBold widgetSearchBtn"> Search </button>)
    private final By searchBtn = By.cssSelector("button.widgetSearchBtn, a.widgetSearchBtn, button[data-cy='submit'], a[data-cy='submit']");

    public MakeMyTripHomePage(WebDriver driver) {
        this.driver = driver;
        int timeout = Integer.parseInt(ConfigReader.get("baseTimeout", "30"));
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeout));
    }

    /** Launches MakeMyTrip URL from config. */
    public void open(String url) {
        driver.get(url);
        logger.info("Navigated to MakeMyTrip: " + url);
        // Wait for page to load
        try {
            wait.until(ExpectedConditions.jsReturnsValue("return document.readyState === 'complete'"));
        } catch (Exception e) {
            logger.warn("document.readyState wait failed: " + e.getMessage());
        }
        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {
        }
        logger.info("Page loaded successfully");
        logger.info("Current URL: " + driver.getCurrentUrl());
        logger.info("Page title: " + driver.getTitle());
        logger.info("Page source length: " + driver.getPageSource().length());
        // Check if we're being redirected or blocked
        String currentUrl = driver.getCurrentUrl();
        if (!currentUrl.contains("makemytrip")) {
            logger.warn("Not on MakeMyTrip domain! Current URL: " + currentUrl);
            logger.info("Page source preview: "
                    + driver.getPageSource().substring(0, Math.min(500, driver.getPageSource().length())));
        }
        // DIAGNOSTIC: Dump page source to file
        try {
            java.io.File diag = new java.io.File(
                    "C:/Users/syedw/AndroidStudioProjects/AutomationFramework/target/pageSourceDiag.txt");
            diag.getParentFile().mkdirs();
            try (java.io.FileWriter fw = new java.io.FileWriter(diag)) {
                fw.write(driver.getPageSource());
            }
            logger.info("Wrote page source to " + diag.getAbsolutePath());
        } catch (Exception diagEx) {
            logger.warn("Page source diagnostic dump failed: " + diagEx.getMessage());
        }
    }

    /** Closes the sign-up/sign-in modal popup if present. */
    public boolean closeLoginPopupIfPresent() {
        try {
            WebElement closeBtn = wait.until(ExpectedConditions.elementToBeClickable(loginPopupCloseBtn));
            closeBtn.click();
            logger.info("Closed sign-up/sign-in popup.");
            return true;
        } catch (TimeoutException e) {
            logger.info("Sign-up/sign-in popup not displayed.");
            return false;
        }
    }

    /** Selects Round Trip option and verifies it is selected. */
    public boolean selectRoundTrip() {
        // DIAGNOSTIC: Dump ALL visible clickable elements and tab/radio patterns
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("=== ALL VISIBLE ELEMENTS ===\n");
            List<WebElement> allElements = driver.findElements(By.xpath("//*"));
            for (WebElement el : allElements) {
                if (el.isDisplayed()) {
                    String tag = el.getTagName();
                    String text = el.getText().trim();
                    String cls = el.getAttribute("class");
                    String id = el.getAttribute("id");
                    String role = el.getAttribute("role");
                    String type = el.getAttribute("type");
                    // Only log potentially interactive elements
                    if ("button".equals(tag) || "a".equals(tag) || "input".equals(tag) || "li".equals(tag) ||
                            "div".equals(tag) || "span".equals(tag) || "label".equals(tag)) {
                        if (!text.isEmpty() || cls != null || id != null || role != null || type != null) {
                            sb.append(tag).append(" class='").append(cls).append("' id='").append(id)
                                    .append("' role='").append(role).append("' type='").append(type).append("' text=['")
                                    .append(text).append("']\n");
                        }
                    }
                }
            }
            // Also search for radio buttons and tab-like structures
            sb.append("\n=== RADIO/CHECKBOX INPUTS ===\n");
            for (WebElement el : driver.findElements(By.cssSelector("input[type='radio'], input[type='checkbox']"))) {
                if (el.isDisplayed()) {
                    sb.append("input type='").append(el.getAttribute("type")).append("' id='")
                            .append(el.getAttribute("id")).append("' name='").append(el.getAttribute("name"))
                            .append("' value='").append(el.getAttribute("value")).append("\n");
                }
            }
            // Check for elements with 'tab' role or aria-selected
            sb.append("\n=== TAB-LIKE ELEMENTS (role=tab or aria-selected) ===\n");
            for (WebElement el : driver.findElements(By.xpath("//*[@role='tab' or @aria-selected]"))) {
                if (el.isDisplayed()) {
                    sb.append(el.getTagName()).append(" role='").append(el.getAttribute("role"))
                            .append("' aria-selected='").append(el.getAttribute("aria-selected")).append("' class='")
                            .append(el.getAttribute("class")).append("' text=['").append(el.getText()).append("']\n");
                }
            }
            // Check for any element containing 'trip' in class or id
            sb.append("\n=== ELEMENTS WITH 'trip' IN CLASS/ID ===\n");
            for (WebElement el : driver.findElements(By.xpath(
                    "//*[contains(@class, 'trip') or contains(@id, 'trip') or contains(@class, 'Trip') or contains(@id, 'Trip')]"))) {
                if (el.isDisplayed()) {
                    sb.append(el.getTagName()).append(" class='").append(el.getAttribute("class")).append("' id='")
                            .append(el.getAttribute("id")).append("' text=['").append(el.getText()).append("']\n");
                }
            }
            java.io.File diag = new java.io.File(
                    "C:/Users/syedw/AndroidStudioProjects/AutomationFramework/target/roundTripDiag.txt");
            diag.getParentFile().mkdirs();
            try (java.io.FileWriter fw = new java.io.FileWriter(diag)) {
                fw.write(sb.toString());
            }
            logger.info("Wrote Round Trip diagnostic to " + diag.getAbsolutePath());
        } catch (Exception diagEx) {
            logger.warn("Round Trip diagnostic dump failed: " + diagEx.getMessage());
        }

        // Try common locators for Round Trip - based on typical MakeMyTrip DOM patterns
        By[] locators = {
                By.cssSelector("li[data-cy='roundTrip']"),
                By.cssSelector("div[data-cy='roundTrip']"),
                By.cssSelector("button[data-cy='roundTrip']"),
                By.xpath("//*[@data-cy='roundTrip']"),
                By.xpath("//*[contains(@data-cy, 'round') and contains(@data-cy, 'Trip')]"),
                By.cssSelector("[data-cy='tripType'] [data-cy*='round']"),
                By.cssSelector("[data-cy='tripType'] [data-cy*='Round']"),
        };

        WebElement roundTrip = null;
        for (By locator : locators) {
            try {
                roundTrip = wait.until(ExpectedConditions.elementToBeClickable(locator));
                if (roundTrip != null && roundTrip.isDisplayed()) {
                    logger.info("Found Round Trip with locator: {}", locator);
                    break;
                }
            } catch (Exception ignored) {
            }
        }

        if (roundTrip == null) {
            // Fallback: text-based search
            try {
                roundTrip = wait.until(ExpectedConditions.elementToBeClickable(
                        By.xpath("//*[contains(text(), 'Round Trip')]")));
            } catch (Exception ignored) {
            }
        }

        if (roundTrip == null) {
            throw new NoSuchElementException("Could not find Round Trip option");
        }

        roundTrip.click();
        try {
            Thread.sleep(500);
        } catch (InterruptedException ignored) {
        }
        String classAttr = roundTrip.getAttribute("class");
        boolean selected = classAttr != null && classAttr.contains("selected");
        String ariaSelected = roundTrip.getAttribute("aria-selected");
        if (!selected && ariaSelected != null) {
            selected = "true".equals(ariaSelected);
        }
        logger.info("Selected Round Trip. Selected state: {}", selected);
        return selected;
    }

    public final By fromCityInput = By.xpath("//input[@placeholder='From']");

    public String firstCitySuggestion = "//li[1]//span[@class='revampedCityName' and contains(normalize-space(.),'city')]";

    /** Selects the From city using autosuggest. */
    public void selectFromCity(String fromCity) {

        wait.until(ExpectedConditions.elementToBeClickable(fromCityField)).click();

        WebElement input = wait.until(ExpectedConditions.elementToBeClickable(fromCityInput));
        input.click();
        input.clear();
        input.sendKeys(fromCity);

        // Retry if React redraws the list between finding and clicking
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(d -> {
                    WebElement option = d.findElement(By.xpath(firstCitySuggestion.replaceAll("city", fromCity)));
                    if (!option.getText().toLowerCase().contains(fromCity.toLowerCase())) {
                        return false;
                    }
                    option.click();
                    return true;
                });

        logger.info("Selected From City: {}", fromCity);
    }

    /** Selects the To city using autosuggest. */
    public void selectToCity(String toCity) {
        wait.until(ExpectedConditions.elementToBeClickable(toCityField)).click();
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(toCityInput));
        input.clear();
        // Type character by character to trigger autosuggest API
        for (char c : toCity.toCharArray()) {
            input.sendKeys(String.valueOf(c));
            try {
                Thread.sleep(200);
            } catch (InterruptedException ignored) {
            }
        }
        // Select the top match in the open listbox: first li[role='option']
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath(firstCitySuggestion.replaceAll("city", toCity))))
                .click();
        logger.info("Selected To City: {}", toCity);
    }

    /**
     * Selects the Departure date as tomorrow and the Return date as 3 days after tomorrow
     * using the DayPicker range calendar.
     */
    public void selectDatesOneMonthAhead() {
        LocalDate departureDate = LocalDate.now().plusDays(1); // Tomorrow
        LocalDate returnDate = departureDate.plusDays(3);

        DateTimeFormatter ariaFmt = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);
        String depAria = departureDate.format(ariaFmt);
        String retAria = returnDate.format(ariaFmt);

        // 1. MakeMyTrip often opens the date picker automatically after selecting the To city.
        // Only click departureField if the DayPicker is not already open.
        List<WebElement> openPickers = driver.findElements(dayPicker);
        boolean isPickerOpen = !openPickers.isEmpty() && openPickers.get(0).isDisplayed();

        if (!isPickerOpen) {
            try {
                wait.until(ExpectedConditions.elementToBeClickable(departureField)).click();
            } catch (Exception e) {
                // If intercepted by calendar header or transparent overlay, use JS click
                WebElement dep = driver.findElement(departureField);
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", dep);
            }
        }
        wait.until(ExpectedConditions.visibilityOfElementLocated(dayPicker));

        // 2. Select departure day (tomorrow) in the range picker
        clickDayCell(depAria);

        // 3. Ensure the DayPicker is open for return date selection
        List<WebElement> pickersAfterDep = driver.findElements(dayPicker);
        boolean isPickerOpenForReturn = !pickersAfterDep.isEmpty() && pickersAfterDep.get(0).isDisplayed();
        if (!isPickerOpenForReturn) {
            try {
                wait.until(ExpectedConditions.elementToBeClickable(returnField)).click();
            } catch (Exception e) {
                WebElement ret = driver.findElement(returnField);
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", ret);
            }
            wait.until(ExpectedConditions.visibilityOfElementLocated(dayPicker));
        }

        // 4. Select return day (3 days later)
        clickDayCell(retAria);

        logger.info("Selected Departure: {} and Return: {}", depAria, retAria);
    }

    /**
     * Clicks a day cell in the DayPicker range calendar by its aria-label.
     * Uses substring matching ([aria-label*='...']) and JavaScript click fallback
     * to safely bypass any overlay or fare badge interception.
     */
    private void clickDayCell(String ariaLabel) {
        By dateLocator = By.cssSelector(
                "div.DayPicker-Day:not(.DayPicker-Day--disabled):not(.DayPicker-Day--outside)"
                        + "[aria-label*='" + ariaLabel + "']");
        for (int i = 0; i < 3; i++) {
            List<WebElement> matches = driver.findElements(dateLocator);
            if (!matches.isEmpty() && matches.get(0).isDisplayed()) {
                try {
                    matches.get(0).click();
                } catch (Exception ex) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", matches.get(0));
                }
                return;
            }
            // Navigate to the next month if the date is not visible yet
            try {
                wait.until(ExpectedConditions.elementToBeClickable(nextMonthBtn)).click();
            } catch (Exception ex) {
                WebElement nextBtn = driver.findElement(nextMonthBtn);
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", nextBtn);
            }
        }
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(dateLocator));
        try {
            el.click();
        } catch (Exception ex) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    /** Selects Regular fare type. */
    public void selectRegularFare() {
        try {
            WebElement regular = wait.until(ExpectedConditions.presenceOfElementLocated(regularFareOption));
            try {
                regular.click();
            } catch (Exception ex) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", regular);
            }
            logger.info("Selected Regular fare type.");
        } catch (TimeoutException e) {
            logger.info("Regular fare type is already selected by default.");
        }
    }

    /**
     * Opens the Traveller widget, selects adult count, clicks NEXT to open the
     * Cabin Class view, selects the matching cabin class card, then clicks DONE.
     *
     * @param adultsCount  number of adults (maps to data-cy="adults-N")
     * @param cabinClass   cabin class text to match (e.g. "Economy", "Business")
     */
    public void selectTravellerAndClass(int adultsCount, String cabinClass) {
        // 1. Open the travellers widget
        try {
            wait.until(ExpectedConditions.elementToBeClickable(travellersField)).click();
        } catch (Exception ex) {
            WebElement tf = driver.findElement(travellersField);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", tf);
        }

        // 2. Select the adult count (li[data-cy='adults-N'])
        By adultLocator = By.cssSelector("li[data-cy='adults-" + adultsCount + "']");
        wait.until(ExpectedConditions.elementToBeClickable(adultLocator)).click();
        logger.info("Selected " + adultsCount + " Adult(s).");

        // 3. Click NEXT to advance to the cabin class view
        try {
            wait.until(ExpectedConditions.elementToBeClickable(applyTravellersBtn)).click();
        } catch (Exception ex) {
            WebElement next = driver.findElement(applyTravellersBtn);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", next);
        }

        // 4. Wait for the cabin class view to appear
        wait.until(ExpectedConditions.visibilityOfElementLocated(cabinClassOnly));

        // 5. Select the matching cabin class card (e.g. contains text 'Economy')
        //    Cards: [0] Economy/Premium Economy, [1] Premium Economy, [2] Business Class, [3] First Class
        By cabinCard = By.xpath(
                "//div[contains(@class,'cabinClassCard') and .//p[contains(@class,'cabinClassName')]"
                        + "[contains(.,'" + cabinClass + "')]]");
        WebElement card = wait.until(ExpectedConditions.elementToBeClickable(cabinCard));
        try {
            card.click();
        } catch (Exception ex) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", card);
        }
        logger.info("Selected cabin class: " + cabinClass);

        // 6. Click DONE to confirm and close the cabin class view
        try {
            wait.until(ExpectedConditions.elementToBeClickable(cabinClassDoneBtn)).click();
        } catch (Exception ex) {
            WebElement done = driver.findElement(cabinClassDoneBtn);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", done);
        }
        logger.info("Cabin class selection confirmed (DONE clicked). " + adultsCount + " Adult(s), " + cabinClass + " class.");
    }

    /**
     * Clicks Search and returns the page load time in ms using Navigation Timing
     * API.
     */
    public long clickSearchAndMeasureLoadTime() {
        try {
            wait.until(ExpectedConditions.elementToBeClickable(searchBtn)).click();
        } catch (Exception ex) {
            WebElement search = driver.findElement(searchBtn);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", search);
        }
        logger.info("Clicked Search button.");
        wait.until(ExpectedConditions.urlContains("flight/search"));
        return measurePageLoadTimeMs();
    }

    /**
     * Measures page load time in milliseconds using JavaScript Navigation Timing
     * API.
     */
    public long measurePageLoadTimeMs() {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        Object loadTime = js.executeScript(
                "var t = window.performance.timing;" +
                        "return (t.loadEventEnd > 0) ? (t.loadEventEnd - t.navigationStart) : (Date.now() - t.navigationStart);");
        long ms = loadTime instanceof Number ? ((Number) loadTime).longValue() : 0L;
        logger.info("Page Load Time (Navigation Timing API): {} ms", ms);
        return ms;
    }
}