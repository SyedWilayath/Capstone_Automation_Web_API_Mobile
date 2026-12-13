package base;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.Status;
import driver.DriverFactory;
import listeners.ExtentReportManager;
import org.apache.logging.log4j.Logger;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import utils.LoggerUtils;
import utils.ScreenshotUtils;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base class for all test cases.
 * Handles driver setup/teardown and ExtentReports lifecycle.
 */
public abstract class BaseTest {

    protected Logger logger = LoggerUtils.getLogger(getClass());
    protected ExtentReports extent = ExtentReportManager.getInstance();
    protected ExtentTest test;
    protected String runTimestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {
        test = extent.createTest(method.getName(), method.getAnnotation(org.testng.annotations.Test.class) != null
                ? method.getAnnotation(org.testng.annotations.Test.class).description()
                : "Automated Test");
        logger.info(">>> Starting test: {}", method.getName());
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (test != null) {
            switch (result.getStatus()) {
                case ITestResult.SUCCESS:
                    test.pass("Test passed successfully");
                    logger.info("Test PASSED: {}", result.getName());
                    break;
                case ITestResult.FAILURE:
                    test.fail(result.getThrowable());
                    logger.error("Test FAILED: {}", result.getName(), result.getThrowable());
                    // Attach screenshot on failure
                    attachScreenshotToReport(result.getThrowable());
                    break;
                case ITestResult.SKIP:
                    test.skip("Test was skipped");
                    logger.warn("Test SKIPPED: {}", result.getName());
                    break;
                default:
                    test.log(Status.INFO, "Test status: " + result.getStatus());
                    break;
            }
        }
        // Clean up driver
        DriverFactory.quitCurrentThreadDriver();
        ExtentReportManager.flushAndClose();
    }

    /**
     * Attaches a screenshot to the Extent report on failure.
     */
    protected void attachScreenshotToReport(Throwable throwable) {
        try {
            String screenshotPath = ScreenshotUtils.takeScreenshot(throwable);
            if (screenshotPath != null) {
                test.fail(throwable, MediaEntityBuilder.createScreenCaptureFromPath(screenshotPath).build());
                logger.info("Screenshot attached to report: {}", screenshotPath);
            }
        } catch (Exception e) {
            logger.warn("Failed to attach screenshot: {}", e.getMessage());
        }
    }
}