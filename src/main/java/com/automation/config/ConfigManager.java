package com.automation.config;

import com.automation.enums.Environment;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration manager for handling application properties
 */
@Getter
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);
    private static ConfigManager instance;
    private final Properties properties;
    private final Environment environment;

    private ConfigManager() {
        properties = new Properties();
        loadProperties();
        String envString = System.getProperty("environment", 
                          properties.getProperty("default.environment", "dev"));
        environment = Environment.fromString(envString);
        logger.info("Initialized ConfigManager with environment: {}", environment);
    }

    public static synchronized ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }

    private void loadProperties() {
        String[] propertyFiles = {
            "config/application.properties",
            "config/database.properties",
            "config/api.properties"
        };

        for (String propertyFile : propertyFiles) {
            try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(propertyFile)) {
                if (inputStream != null) {
                    properties.load(inputStream);
                    logger.info("Loaded properties from: {}", propertyFile);
                } else {
                    logger.warn("Property file not found: {}", propertyFile);
                }
            } catch (IOException e) {
                logger.error("Error loading properties from {}: {}", propertyFile, e.getMessage());
            }
        }

        // Override with system properties
        properties.putAll(System.getProperties());
    }

    public String getProperty(String key) {
        return properties.getProperty(key);
    }

    public String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public int getIntProperty(String key, int defaultValue) {
        try {
            return Integer.parseInt(getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            logger.warn("Invalid integer value for key {}, using default: {}", key, defaultValue);
            return defaultValue;
        }
    }

    public boolean getBooleanProperty(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getProperty(key, String.valueOf(defaultValue)));
    }

    public long getLongProperty(String key, long defaultValue) {
        try {
            return Long.parseLong(getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            logger.warn("Invalid long value for key {}, using default: {}", key, defaultValue);
            return defaultValue;
        }
    }

    // API Configuration
    public String getBaseUrl() {
        return getProperty("api.base.url", environment.getBaseUrl());
    }

    public String getUsersApiUrl() {
        return getProperty("api.users.url", "https://reqres.in/api");
    }

    public String getProductsApiUrl() {
        return getProperty("api.products.url", "https://fakestoreapi.com");
    }

    public String getAuthApiUrl() {
        return getProperty("api.auth.url", "https://reqres.in/api");
    }

    public int getApiTimeout() {
        return getIntProperty("api.timeout", 30000);
    }

    public int getMaxRetries() {
        return getIntProperty("api.max.retries", 3);
    }

    // Database Configuration
    public boolean isDatabaseEnabled() {
        return getBooleanProperty("db.enabled", true);
    }

    public String getDbUrl() {
        return getProperty("db.url", environment.getDbUrl());
    }

    public String getDbUser() {
        return getProperty("db.user", environment.getDbUser());
    }

    public String getDbPassword() {
        return getProperty("db.password", environment.getDbPassword());
    }

    public int getDbMaxPoolSize() {
        return getIntProperty("db.max.pool.size", 10);
    }

    public int getDbConnectionTimeout() {
        return getIntProperty("db.connection.timeout", 30000);
    }

    // Test Configuration
    public int getThreadCount() {
        return getIntProperty("test.thread.count", 5);
    }

    public boolean isParallelExecution() {
        return getBooleanProperty("test.parallel.execution", true);
    }

    public long getDefaultResponseTimeout() {
        return getLongProperty("test.response.timeout", 5000);
    }

    public boolean isAllureReportEnabled() {
        return getBooleanProperty("test.allure.enabled", true);
    }
}
