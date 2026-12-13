package utils;

import org.yaml.snakeyaml.Yaml;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Utility class for reading configuration from multiple sources:
 * - config.properties (main configuration)
 * - environment.yml (environment-specific config)
 * - api-config.properties (API specific config)
 */
public class ConfigReader {
    private static final String PROPERTIES_FILE = "src/test/resources/config/config.properties";
    private static final String ENV_FILE = "src/test/resources/config/environment.yml";
    private static final String API_FILE = "src/test/resources/config/api-config.properties";

    private static Properties properties;
    private static Yaml yaml;
    private static Map<String, Object> environmentConfig;
    private static Properties apiConfig;
    private static String currentEnvironment;

    static {
        loadProperties();
        loadEnvironmentYml();
        loadApiConfig();
        initCurrentEnvironment();
    }

    /**
     * Load main config.properties file.
     */
    private static void loadProperties() {
        properties = new Properties();
        try (InputStream input = new FileInputStream(PROPERTIES_FILE)) {
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config.properties from " + PROPERTIES_FILE, e);
        }
    }

    /**
     * Load environment.yml file.
     */
    private static void loadEnvironmentYml() {
        yaml = new Yaml();
        try (InputStream input = new FileInputStream(ENV_FILE)) {
            environmentConfig = yaml.load(input);
            if (environmentConfig == null) {
                environmentConfig = new HashMap<>();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load environment.yml from " + ENV_FILE, e);
        }
    }

    /**
     * Load api-config.properties file.
     */
    private static void loadApiConfig() {
        apiConfig = new Properties();
        try (InputStream input = new FileInputStream(API_FILE)) {
            apiConfig.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load api-config.properties from " + API_FILE, e);
        }
    }

    /**
     * Initialize current environment from system property or default to 'dev'.
     */
    private static void initCurrentEnvironment() {
        currentEnvironment = System.getProperty("env", "dev").toLowerCase();
        if (!environmentConfig.containsKey(currentEnvironment)) {
            throw new IllegalArgumentException("Environment '" + currentEnvironment + "' not found in environment.yml. Available: " + environmentConfig.keySet());
        }
    }

    /**
     * Get the raw Properties object.
     */
    public static Properties getProperties() {
        return properties;
    }

    /**
     * Get a property value as String.
     * System property (-Dkey=value) takes precedence over config file.
     */
    public static String get(String key) {
        String override = System.getProperty(key);
        if (override != null && !override.trim().isEmpty()) {
            return override.trim();
        }
        return properties.getProperty(key);
    }

    /**
     * Get a property value as String with default.
     * System property (-Dkey=value) takes precedence over config file.
     */
    public static String get(String key, String defaultValue) {
        String override = System.getProperty(key);
        if (override != null && !override.trim().isEmpty()) {
            return override.trim();
        }
        return properties.getProperty(key, defaultValue);
    }

    /**
     * Get a property value as int.
     */
    public static int getInt(String key) {
        String value = get(key);
        if (value == null) {
            throw new IllegalArgumentException("Property not found: " + key);
        }
        return Integer.parseInt(value.trim());
    }

    /**
     * Get a property value as int with default.
     */
    public static int getInt(String key, int defaultValue) {
        String value = get(key);
        if (value == null) {
            return defaultValue;
        }
        return Integer.parseInt(value.trim());
    }

    /**
     * Get a property value as boolean.
     */
    public static boolean getBoolean(String key) {
        String value = get(key);
        if (value == null) {
            throw new IllegalArgumentException("Property not found: " + key);
        }
        return Boolean.parseBoolean(value.trim());
    }

    /**
     * Get a property value as boolean with default.
     */
    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }

    /**
     * Get current environment name (dev, test, prod).
     */
    public static String getEnvironment() {
        return currentEnvironment;
    }

    /**
     * Get a WebDriver binary path for the given property key
     * (e.g., "webdriver.chrome.driver", "webdriver.gecko.driver").
     * A system property (-D...) takes precedence over config.properties.
     *
     * @return the trimmed path, or null if not configured (caller should
     * fall back to Selenium Manager auto-download).
     */
    public static String getDriverPath(String key) {
        String override = System.getProperty(key);
        if (override != null && !override.trim().isEmpty()) {
            return override.trim();
        }
        String value = properties.getProperty(key, "").trim();
        return value.isEmpty() ? null : value;
    }

    /**
     * Get a value from environment.yml for current environment.
     * Supports nested keys using dot notation (e.g., "base_url", "api.timeout").
     */
    public static String getEnvValue(String key) {
        Map<String, Object> envMap = (Map<String, Object>) environmentConfig.get(currentEnvironment);
        if (envMap == null) {
            throw new IllegalArgumentException("Environment config not found for: " + currentEnvironment);
        }

        // Support nested keys with dot notation
        String[] parts = key.split("\\.");
        Object value = envMap;
        for (String part : parts) {
            if (value instanceof Map) {
                value = ((Map<?, ?>) value).get(part);
            } else {
                return null;
            }
        }
        return value != null ? value.toString() : null;
    }

    /**
     * Get a value from environment.yml for current environment with default.
     */
    public static String getEnvValue(String key, String defaultValue) {
        String value = getEnvValue(key);
        return value != null ? value : defaultValue;
    }

    /**
     * Get the raw api-config Properties object.
     */
    public static Properties getApiConfig() {
        return apiConfig;
    }

    /**
     * Get a value from api-config.properties.
     */
    public static String getApiConfig(String key) {
        return apiConfig.getProperty(key);
    }

    /**
     * Get a value from api-config.properties with default.
     */
    public static String getApiConfig(String key, String defaultValue) {
        return apiConfig.getProperty(key, defaultValue);
    }

    /**
     * Get api-config value as int.
     */
    public static int getApiConfigInt(String key) {
        String value = getApiConfig(key);
        if (value == null) {
            throw new IllegalArgumentException("API config property not found: " + key);
        }
        return Integer.parseInt(value.trim());
    }

    /**
     * Get api-config value as int with default.
     */
    public static int getApiConfigInt(String key, int defaultValue) {
        String value = getApiConfig(key);
        if (value == null) {
            return defaultValue;
        }
        return Integer.parseInt(value.trim());
    }

    /**
     * Get api-config value as boolean.
     */
    public static boolean getApiConfigBoolean(String key) {
        String value = getApiConfig(key);
        if (value == null) {
            throw new IllegalArgumentException("API config property not found: " + key);
        }
        return Boolean.parseBoolean(value.trim());
    }

    /**
     * Get api-config value as boolean with default.
     */
    public static boolean getApiConfigBoolean(String key, boolean defaultValue) {
        String value = getApiConfig(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }

    /**
     * Override current environment (useful for testing).
     */
    public static void setEnvironment(String env) {
        if (!environmentConfig.containsKey(env)) {
            throw new IllegalArgumentException("Environment '" + env + "' not found in environment.yml");
        }
        currentEnvironment = env;
    }

    /**
     * Reload all configurations from files.
     */
    public static void reload() {
        loadProperties();
        loadEnvironmentYml();
        loadApiConfig();
        initCurrentEnvironment();
    }
}