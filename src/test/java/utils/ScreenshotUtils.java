package utils;

import driver.DriverFactory;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utility class for taking and managing screenshots.
 */
public class ScreenshotUtils {
    private static final String SCREENSHOT_DIR = "reports/screenshots/";
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private ScreenshotUtils() {
        // Private constructor to prevent instantiation
    }

    /**
     * Take a screenshot using the current thread's driver.
     *
     * @return path to the saved screenshot file
     */
    public static String takeScreenshot() {
        return takeScreenshot(generateScreenshotName("screenshot"));
    }

    /**
     * Take a screenshot named after the throwable class.
     *
     * @param throwable the throwable to name the screenshot after
     * @return path to the saved screenshot file
     */
    public static String takeScreenshot(Throwable throwable) {
        String name = throwable != null ? throwable.getClass().getSimpleName() : "error";
        return takeScreenshot(generateScreenshotName(name));
    }

    /**
     * Take a screenshot with a specific WebDriver and name.
     *
     * @param driver the WebDriver to take screenshot with
     * @param name the base name for the screenshot file
     * @return path to the saved screenshot file
     */
    public static String takeScreenshotWithDriver(WebDriver driver, String name) {
        return takeScreenshot(driver, generateScreenshotName(name));
    }

    /**
     * Take a screenshot with the current thread's driver and custom name.
     *
     * @param name the base name for the screenshot file
     * @return path to the saved screenshot file
     */
    public static String takeScreenshot(String name) {
        WebDriver driver = DriverFactory.getWebDriver();
        return takeScreenshotWithDriver(driver, name);
    }

    /**
     * Core screenshot taking method.
     *
     * @param driver the WebDriver to use
     * @param fileName the complete file name (with extension)
     * @return path to the saved screenshot file, or null if failed
     */
    public static String takeScreenshot(WebDriver driver, String fileName) {
        if (driver == null) {
            System.err.println("Cannot take screenshot: WebDriver is null");
            return null;
        }

        try {
            // Create screenshot directory if not exists
            createScreenshotDirectory();

            // Take screenshot
            File srcFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);

            // Determine destination path
            Path destPath = Paths.get(SCREENSHOT_DIR, fileName);

            // Copy file
            Files.copy(srcFile.toPath(), destPath);

            String absolutePath = destPath.toAbsolutePath().toString();
            System.out.println("Screenshot saved: " + absolutePath);
            return absolutePath;

        } catch (org.openqa.selenium.NoSuchSessionException e) {
            // Session already dead — browser crashed; skip screenshot
            System.err.println("Screenshot skipped: browser session already ended (NoSuchSessionException)");
            return null;
        } catch (Exception e) {
            System.err.println("Failed to take screenshot: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Save a screenshot to a specific path.
     *
     * @param driver the WebDriver to use
     * @param path the full path to save the screenshot
     */
    public static void saveScreenshot(WebDriver driver, String path) {
        if (driver == null) {
            System.err.println("Cannot save screenshot: WebDriver is null");
            return;
        }

        try {
            File srcFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Path destPath = Paths.get(path);

            // Create parent directories if needed
            Files.createDirectories(destPath.getParent());

            Files.copy(srcFile.toPath(), destPath);
            System.out.println("Screenshot saved to: " + path);

        } catch (IOException e) {
            System.err.println("Failed to save screenshot to " + path + ": " + e.getMessage());
        }
    }

    /**
     * Generate a screenshot file name with timestamp.
     *
     * @param baseName the base name for the screenshot
     * @return formatted file name with .png extension
     */
    private static String generateScreenshotName(String baseName) {
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        return baseName + "_" + timestamp + ".png";
    }

    /**
     * Create the screenshot directory if it doesn't exist.
     */
    private static void createScreenshotDirectory() {
        try {
            Path dirPath = Paths.get(SCREENSHOT_DIR);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }
        } catch (IOException e) {
            System.err.println("Failed to create screenshot directory: " + e.getMessage());
        }
    }

    /**
     * Get the screenshot directory path.
     *
     * @return the screenshot directory path
     */
    public static String getScreenshotDir() {
        return SCREENSHOT_DIR;
    }
}