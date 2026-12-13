package driver;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import utils.ConfigReader;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe DriverFactory supporting Chrome and Firefox.
 * Browser selection is controlled by config property "browser"
 * (chrome|firefox).
 */
public class DriverFactory {
    private static final Logger logger = LogManager.getLogger(DriverFactory.class);
    private static final Map<String, WebDriver> drivers = new ConcurrentHashMap<>();

    private static String getThreadKey() {
        return Thread.currentThread().getName();
    }

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    public static WebDriver getWebDriver() {
        if (DRIVER.get() == null) {
            String browser = ConfigReader.get("browser", "chrome").toLowerCase();
            boolean remote = ConfigReader.getBoolean("remote", false);
            WebDriver driver;

            if (remote) {
                driver = createRemoteDriver(browser);
            } else {
                switch (browser) {
                    case "firefox":
                        driver = createFirefoxDriver();
                        break;
                    case "chrome":
                    default:
                        driver = createChromeDriver();
                        break;
                }
            }

            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
            DRIVER.set(driver);
        }
        return DRIVER.get();
    }

    private static WebDriver createChromeDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);
        options.addArguments("--disable-notifications");

        if (ConfigReader.getBoolean("browser.headless", false)) {
            options.addArguments("--headless=new", "--window-size=1920,1080");
        } else {
            options.addArguments("--start-maximized");
        }
        if (ConfigReader.getBoolean("browser.incognito", false)) {
            options.addArguments("--incognito");
        }

        logger.info("Starting ChromeDriver (headless={}, incognito={})",
                ConfigReader.getBoolean("browser.headless", false),
                ConfigReader.getBoolean("browser.incognito", false));
        return new ChromeDriver(options);
    }

    private static WebDriver createFirefoxDriver() {
        FirefoxOptions options = new FirefoxOptions();
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);

        // Anti-detection: disable webdriver flag
        options.addArguments("--disable-blink-features=AutomationControlled");

        if (ConfigReader.getBoolean("browser.headless", false)) {
            options.addArguments("--headless", "--width=1920", "--height=1080");
        } else {
            options.addArguments("--start-maximized");
        }
        if (ConfigReader.getBoolean("browser.incognito", false)) {
            options.addArguments("--private");
        }

        // Disable automation detection via preferences
        options.addPreference("dom.webdriver.enabled", false);
        options.addPreference("useAutomationExtension", false);
        options.addPreference("general.useragent.override",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:162.0) Gecko/20100101 Firefox/162.0");
        options.addPreference("privacy.resistFingerprinting", false);
        options.addPreference("network.http.referer.default_policy", 2);
        options.addPreference("network.http.referer.default_policy.pbmode", 2);
        options.addPreference("network.http.referer.disallow_cross_origin_referrer", false);
        options.addPreference("network.http.referer.hideReferrerExtras", false);

        logger.info("Starting FirefoxDriver (headless={}, incognito={})",
                ConfigReader.getBoolean("browser.headless", false),
                ConfigReader.getBoolean("browser.incognito", false));
        return new FirefoxDriver(options);
    }

    private static WebDriver createRemoteDriver(String browser) {
        String gridUrl = ConfigReader.get("grid.url", "http://localhost:4444/wd/hub");
        URL url;
        try {
            url = new URL(gridUrl);
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid grid.url: " + gridUrl, e);
        }

        WebDriver driver;
        switch (browser) {
            case "firefox":
                FirefoxOptions ffOptions = new FirefoxOptions();
                ffOptions.setPageLoadStrategy(PageLoadStrategy.EAGER);
                ffOptions.addArguments("--disable-blink-features=AutomationControlled");
                if (ConfigReader.getBoolean("browser.headless", false)) {
                    ffOptions.addArguments("--headless", "--width=1920", "--height=1080");
                }
                if (ConfigReader.getBoolean("browser.incognito", false)) {
                    ffOptions.addArguments("--private");
                }
                ffOptions.addPreference("dom.webdriver.enabled", false);
                ffOptions.addPreference("useAutomationExtension", false);
                // Grid metadata capabilities
                applyGridCapabilities(ffOptions);
                driver = new RemoteWebDriver(url, ffOptions);
                break;
            case "chrome":
            default:
                ChromeOptions chOptions = new ChromeOptions();
                chOptions.addArguments("--disable-blink-features=AutomationControlled");
                chOptions.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
                chOptions.setExperimentalOption("useAutomationExtension", false);
                chOptions.setPageLoadStrategy(PageLoadStrategy.EAGER);
                chOptions.addArguments("--disable-notifications");
                if (ConfigReader.getBoolean("browser.headless", false)) {
                    chOptions.addArguments("--headless=new", "--window-size=1920,1080");
                }
                if (ConfigReader.getBoolean("browser.incognito", false)) {
                    chOptions.addArguments("--incognito");
                }
                // Grid metadata capabilities
                applyGridCapabilities(chOptions);
                driver = new RemoteWebDriver(url, chOptions);
                break;
        }

        logger.info("Starting RemoteWebDriver on {} (browser={}, headless={}, incognito={})",
                gridUrl, browser,
                ConfigReader.getBoolean("browser.headless", false),
                ConfigReader.getBoolean("browser.incognito", false));
        return driver;
    }

    /**
     * Applies Selenium Grid metadata capabilities (browserVersion, platformName,
     * se:name, etc.)
     * Reads from config properties with 'grid.' prefix.
     */
    private static void applyGridCapabilities(org.openqa.selenium.MutableCapabilities options) {
        String browserVersion = ConfigReader.get("grid.browserVersion", "");
        if (!browserVersion.isEmpty()) {
            options.setCapability("browserVersion", browserVersion);
        }
        String platformName = ConfigReader.get("grid.platformName", "");
        if (!platformName.isEmpty()) {
            options.setCapability("platformName", platformName);
        }
        String testName = ConfigReader.get("grid.testName", "");
        if (!testName.isEmpty()) {
            options.setCapability("se:name", testName);
        }
        String buildName = ConfigReader.get("grid.buildName", "");
        if (!buildName.isEmpty()) {
            options.setCapability("se:build", buildName);
        }
        String sampleMetadata = ConfigReader.get("grid.sampleMetadata", "");
        if (!sampleMetadata.isEmpty()) {
            options.setCapability("se:sampleMetadata", sampleMetadata);
        }
        // Additional custom capabilities with grid.capability.* prefix
        // e.g., grid.capability.myCustom=value
    }

    public static void quitWebDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                DRIVER.remove();
            }
        }
    }

    /**
     * Quit driver for current thread.
     */
    public static void quitCurrentThreadDriver() {
        String key = getThreadKey();
        WebDriver driver = drivers.remove(key);
        if (driver != null) {
            try {
                driver.quit();
                logger.info("Quit WebDriver for thread: {}", key);
            } catch (Exception e) {
                logger.warn("Error quitting WebDriver for thread {}: {}", key, e.getMessage());
            }
        }
    }

    /**
     * Quit all active drivers.
     */
    public static void quitAllDrivers() {
        drivers.forEach((key, driver) -> {
            if (driver != null) {
                try {
                    driver.quit();
                    logger.info("Quit WebDriver for thread: {}", key);
                } catch (Exception e) {
                    logger.warn("Error quitting WebDriver {}: {}", key, e.getMessage());
                }
            }
        });
        drivers.clear();
    }
}