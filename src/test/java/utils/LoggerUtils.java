package utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Utility class for obtaining Log4j2 Logger instances.
 * Provides a simple wrapper around LogManager.
 */
public class LoggerUtils {
    private LoggerUtils() {
        // Private constructor to prevent instantiation
    }

    /**
     * Get a Logger instance for the given class.
     *
     * @param clazz the class to get a logger for
     * @return Logger instance
     */
    public static Logger getLogger(Class<?> clazz) {
        return LogManager.getLogger(clazz);
    }

    /**
     * Get a Logger instance for the given name.
     *
     * @param name the name of the logger
     * @return Logger instance
     */
    public static Logger getLogger(String name) {
        return LogManager.getLogger(name);
    }
}