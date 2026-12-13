package listeners;

import org.apache.logging.log4j.Logger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;
import utils.LoggerUtils;

/**
 * TestNG RetryAnalyzer implementation.
 * Retries failed tests up to a configurable maximum number of times.
 */
public class RetryAnalyzer implements IRetryAnalyzer {
    private static final Logger logger = LoggerUtils.getLogger(RetryAnalyzer.class);
    private static final int DEFAULT_MAX_RETRY = 3;

    private final int maxRetries;
    private int retryCount = 0;

    public RetryAnalyzer() {
        this(DEFAULT_MAX_RETRY);
    }

    private RetryAnalyzer(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    /**
     * Determines if the test should be retried.
     *
     * @param result the test result
     * @return true if the test should be retried
     */
    @Override
    public boolean retry(ITestResult result) {
        if (retryCount < maxRetries) {
            retryCount++;
            logger.warn("Retrying test: {} (attempt {}/{})", result.getName(), retryCount, maxRetries);
            return true;
        }
        logger.error("Max retries exhausted for test: {}", result.getName());
        return false;
    }

    /**
     * Create a RetryAnalyzer with a custom max retry count.
     *
     * @param maxRetries maximum number of retries
     * @return configured RetryAnalyzer
     */
    public static RetryAnalyzer withRetries(int maxRetries) {
        return new RetryAnalyzer(maxRetries);
    }
}
