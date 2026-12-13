package listeners;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.apache.logging.log4j.Logger;
import utils.ConfigReader;
import utils.LoggerUtils;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe singleton manager for ExtentReports instances.
 * Creates and manages one ExtentReports per thread.
 * Updated for ExtentReports 5.x (ExtentSparkReporter instead of ExtentHtmlReporter).
 */
public class ExtentReportManager {
    private static final Logger logger = LoggerUtils.getLogger(ExtentReportManager.class);
    private static final Map<String, ExtentReports> extentReports = new ConcurrentHashMap<>();
    private static final String REPORTS_DIR = "reports/extent/";

    private ExtentReportManager() {
        // Private constructor for singleton
    }

    /**
     * Get or create an ExtentReports instance for the current thread.
     */
    public static ExtentReports getInstance() {
        String threadName = Thread.currentThread().getName();
        return extentReports.computeIfAbsent(threadName, k -> createReport());
    }

    /**
     * Create a new ExtentReports instance with Spark reporter (ExtentReports 5.x).
     */
    private static ExtentReports createReport() {
        // Create reports directory if not exists
        File reportsDir = new File(REPORTS_DIR);
        if (!reportsDir.exists()) {
            reportsDir.mkdirs();
        }

        String fileName = "test-results-" + System.currentTimeMillis() + ".html";
        String filePath = REPORTS_DIR + fileName;

        ExtentSparkReporter sparkReporter = new ExtentSparkReporter(filePath);
        sparkReporter.config().setReportName("Automation Test Report");
        sparkReporter.config().setDocumentTitle("Automation Framework - Test Results");
        // ChartLocation.TOP is not available in ExtentReports 5.x
        sparkReporter.config().setTheme(Theme.DARK);
        sparkReporter.config().setEncoding("utf-8");

        ExtentReports extent = new ExtentReports();
        extent.attachReporter(sparkReporter);

        // Add system info
        Map<String, String> systemInfo = new HashMap<>();
        systemInfo.put("Environment", ConfigReader.getEnvironment());
        systemInfo.put("Java Version", System.getProperty("java.version"));
        systemInfo.put("OS", System.getProperty("os.name"));
        systemInfo.put("User", System.getProperty("user.name"));
        extent.setSystemInfo("Test Environment", systemInfo.get("Environment"));
        extent.setSystemInfo("Java Version", systemInfo.get("Java Version"));
        extent.setSystemInfo("OS", systemInfo.get("OS"));
        extent.setSystemInfo("User", systemInfo.get("User"));

        logger.info("Created ExtentReports instance: {}", filePath);
        return extent;
    }

    /**
     * Flush and close the report for the current thread.
     */
    public static void flushAndClose() {
        String threadName = Thread.currentThread().getName();
        ExtentReports extent = extentReports.remove(threadName);
        if (extent != null) {
            extent.flush();
            logger.info("Flushed and closed ExtentReports for thread: {}", threadName);
        }
    }

    /**
     * Get all active report instances.
     */
    public static Map<String, ExtentReports> getAllInstances() {
        return new HashMap<>(extentReports);
    }

    /**
     * Check if an instance exists for the current thread.
     */
    public static boolean hasInstance() {
        String threadName = Thread.currentThread().getName();
        return extentReports.containsKey(threadName);
    }
}