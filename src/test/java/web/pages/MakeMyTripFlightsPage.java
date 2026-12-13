package web.pages;

import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.ConfigReader;
import utils.LoggerUtils;

import java.time.Duration;
import java.util.*;

/**
 * Page Object for MakeMyTrip Flight Search Results Page.
 * Lists Air India & IndiGo flights in two tables, selects cheapest onward/return, and proceeds to booking.
 */
public class MakeMyTripFlightsPage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Logger logger = LoggerUtils.getLogger(getClass());

    // Locators
    private final By paneViewsLoc = By.cssSelector("div.splitVw > div.paneView, div.paneView, div.panelView");
    private final By flightCards = By.cssSelector("label.splitViewListing");
    private final By airlineNameLoc = By.cssSelector("div.flightCard__airlineHeading");
    // Flight number not available in current DOM
    private final By priceLoc = By.cssSelector("span.fareBlock__fareValue");
    private final By depTimeLoc = By.cssSelector("div.flightCard__timeBlock:not(.flightCard__timeBlock--arr) span.flightCard__time");
    private final By arrTimeLoc = By.cssSelector("div.flightCard__timeBlock--arr span.flightCard__time");
    private final By durationLoc = By.cssSelector("div.stop-info p.boldFont font");
    private final By bookNowBtn = By.xpath("//button[contains(text(),'Book Now') or contains(text(),'BOOK NOW')]");

    public MakeMyTripFlightsPage(WebDriver driver) {
        this.driver = driver;
        int timeout = Integer.parseInt(ConfigReader.get("baseTimeout", "30"));
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeout));
    }

    /**
     * Collects Air India and IndiGo flights for both Onward and Return sections (divided into paneViews).
     * Prints them in two tables:
     * Table 1: Journey Type, Airline & Price
     * Table 2: Journey Type, Departure Time, Arrival Time & Duration
     * Handles lazy-loading by scrolling until all cards are loaded.
     */
    public List<Map<String, String>> listAirIndiaAndIndigoFlights(List<String> targetAirlines) {
        wait.until(ExpectedConditions.presenceOfElementLocated(flightCards));
        
        // Scroll to load all lazy-loaded cards
        scrollToLoadAllCards();

        List<WebElement> paneViews = driver.findElements(paneViewsLoc);
        List<Map<String, String>> matchedFlights = new ArrayList<>();

        if (paneViews.size() >= 2) {
            // Split view with Onward (pane 0) and Return (pane 1)
            extractFlightsFromPane(paneViews.get(0), "Onward", targetAirlines, matchedFlights);
            extractFlightsFromPane(paneViews.get(1), "Return", targetAirlines, matchedFlights);
        } else {
            // Fallback: single pane or flat list
            extractFlightsFromContainer(driver, "Onward", targetAirlines, matchedFlights);
        }

        // Table 1: Airline & Price (organized by Onward and Return)
        logger.info("=== TABLE 1: Airline & Price ===");
        logger.info(String.format("%-10s | %-20s | %-15s", "Journey", "Airline", "Price"));
        for (Map<String, String> f : matchedFlights) {
            logger.info(String.format("%-10s | %-20s | %-15s", f.get("journeyType"), f.get("airline"), f.get("price")));
        }

        // Table 2: Departure, Arrival & Duration (organized by Onward and Return)
        logger.info("=== TABLE 2: Departure, Arrival & Duration ===");
        logger.info(String.format("%-10s | %-15s | %-15s | %-15s", "Journey", "Departure", "Arrival", "Duration"));
        for (Map<String, String> f : matchedFlights) {
            logger.info(String.format("%-10s | %-15s | %-15s | %-15s",
                    f.get("journeyType"), f.get("departure"), f.get("arrival"), f.get("duration")));
        }

        return matchedFlights;
    }

    private void extractFlightsFromPane(WebElement pane, String journeyType, List<String> targetAirlines, List<Map<String, String>> results) {
        List<WebElement> cards = pane.findElements(flightCards);
        for (WebElement card : cards) {
            String airline = safeText(card, airlineNameLoc);
            boolean matches = targetAirlines.stream()
                    .anyMatch(a -> airline.toLowerCase().contains(a.toLowerCase()));
            if (!matches) continue;

            Map<String, String> info = new LinkedHashMap<>();
            info.put("journeyType", journeyType);
            info.put("airline", airline);
            info.put("price", safeText(card, priceLoc));
            info.put("departure", safeText(card, depTimeLoc));
            info.put("arrival", safeText(card, arrTimeLoc));
            info.put("duration", safeText(card, durationLoc));
            results.add(info);
        }
    }

    private void extractFlightsFromContainer(WebDriver driver, String journeyType, List<String> targetAirlines, List<Map<String, String>> results) {
        List<WebElement> cards = driver.findElements(flightCards);
        for (WebElement card : cards) {
            String airline = safeText(card, airlineNameLoc);
            boolean matches = targetAirlines.stream()
                    .anyMatch(a -> airline.toLowerCase().contains(a.toLowerCase()));
            if (!matches) continue;

            Map<String, String> info = new LinkedHashMap<>();
            info.put("journeyType", journeyType);
            info.put("airline", airline);
            info.put("price", safeText(card, priceLoc));
            info.put("departure", safeText(card, depTimeLoc));
            info.put("arrival", safeText(card, arrTimeLoc));
            info.put("duration", safeText(card, durationLoc));
            results.add(info);
        }
    }

    /** Selects the first available Air India/IndiGo flights for onward and return, clicks Book Now, then clicks CONTINUE and BOOK NOW. */
    public void selectCheapestFlightsAndBook() {
        List<WebElement> paneViews = driver.findElements(paneViewsLoc);
        
        // 1. Select first matching Air India or IndiGo flight in Onward (pane 0) and Return (pane 1)
        if (paneViews.size() >= 2) {
            selectFirstMatchingFlightInPane(paneViews.get(0), "Onward");
            selectFirstMatchingFlightInPane(paneViews.get(1), "Return");
        } else {
            // Fallback
            List<WebElement> cards = driver.findElements(flightCards);
            if (!cards.isEmpty()) {
                cards.get(0).click();
                logger.info("Selected first flight card in single view.");
            }
        }

        // 2. Click Book Now button (e.g. <button ... class="splitFooterButton ...">Book Now</button>)
        WebElement bookBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button.splitFooterButton, button[id*='bookbutton']")));
        bookBtn.click();
        logger.info("Clicked initial Book Now button for roundtrip.");

        // 3. Click CONTINUE button (<button type="button" class="button buttonPrimary buttonBig fontSize14">CONTINUE</button>)
        WebElement continueBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[normalize-space()='CONTINUE' or contains(@class,'buttonPrimary') and contains(text(),'CONTINUE')]")));
        continueBtn.click();
        logger.info("Clicked CONTINUE button.");

        // 4. Click final BOOK NOW button (<button type="button" class="button buttonPrimary buttonBig fontSize14">BOOK NOW</button>)
        WebElement finalBookBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[normalize-space()='BOOK NOW' or (contains(@class,'buttonPrimary') and contains(text(),'BOOK NOW'))]")));
        finalBookBtn.click();
        logger.info("Clicked final BOOK NOW button.");
    }

    private void selectFirstMatchingFlightInPane(WebElement pane, String journeyType) {
        List<WebElement> cards = pane.findElements(flightCards);
        for (WebElement card : cards) {
            String airline = safeText(card, airlineNameLoc);
            if (airline.toLowerCase().contains("air india") || airline.toLowerCase().contains("indigo")) {
                card.click();
                logger.info("Selected " + journeyType + " flight: " + airline);
                return;
            }
        }
        // Fallback to first card if none matched
        if (!cards.isEmpty()) {
            cards.get(0).click();
            logger.info("Selected first available " + journeyType + " flight (fallback).");
        }
    }

    private String safeText(WebElement parent, By locator) {
        List<WebElement> els = parent.findElements(locator);
        return els.isEmpty() ? "N/A" : els.get(0).getText().trim();
    }

    /**
     * Scrolls down the page to trigger lazy-loading of all flight cards.
     * Continues scrolling until no new cards appear after a scroll.
     */
    private void scrollToLoadAllCards() {
        int previousCount = 0;
        int sameCountIterations = 0;
        int maxSameCountIterations = 3;
        
        while (sameCountIterations < maxSameCountIterations) {
            List<WebElement> cards = driver.findElements(flightCards);
            int currentCount = cards.size();
            
            if (currentCount == previousCount) {
                sameCountIterations++;
            } else {
                sameCountIterations = 0;
                previousCount = currentCount;
            }
            
            if (sameCountIterations >= maxSameCountIterations) {
                break;
            }
            
            // Scroll down by viewport height
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "window.scrollBy(0, window.innerHeight);");
            
            // Wait for potential new cards to load
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        // Scroll back to top for consistent extraction
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("window.scrollTo(0, 0);");
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
