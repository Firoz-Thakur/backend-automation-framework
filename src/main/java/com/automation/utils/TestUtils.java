package com.automation.utils;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.asserts.SoftAssert;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.UUID;

/**
 * Utility class providing common test helper methods
 */
public class TestUtils {
    private static final Logger logger = LoggerFactory.getLogger(TestUtils.class);
    private final SoftAssert softAssert;
    private final Random random;

    public TestUtils() {
        this.softAssert = new SoftAssert();
        this.random = new Random();
    }

    /**
     * Generate random string with prefix
     */
    public String generateRandomString(String prefix) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 8);
        return prefix + "_" + timestamp + "_" + randomSuffix;
    }

    /**
     * Generate random email
     */
    public String generateRandomEmail() {
        return generateRandomString("user") + "@automation.test";
    }

    /**
     * Generate random phone number
     */
    public String generateRandomPhoneNumber() {
        StringBuilder phone = new StringBuilder("+1");
        for (int i = 0; i < 10; i++) {
            phone.append(random.nextInt(10));
        }
        return phone.toString();
    }

    /**
     * Generate random integer within range
     */
    public int generateRandomInt(int min, int max) {
        return random.nextInt(max - min + 1) + min;
    }

    /**
     * Generate random boolean
     */
    public boolean generateRandomBoolean() {
        return random.nextBoolean();
    }

    /**
     * Soft assertion methods
     */
    public void softAssertEquals(Object actual, Object expected, String message) {
        softAssert.assertEquals(actual, expected, message);
        logger.info("Soft Assert - {}: Expected [{}], Actual [{}]", message, expected, actual);
    }

    public void softAssertTrue(boolean condition, String message) {
        softAssert.assertTrue(condition, message);
        logger.info("Soft Assert - {}: {}", message, condition);
    }

    public void softAssertFalse(boolean condition, String message) {
        softAssert.assertFalse(condition, message);
        logger.info("Soft Assert - {}: {}", message, !condition);
    }

    public void softAssertNotNull(Object object, String message) {
        softAssert.assertNotNull(object, message);
        logger.info("Soft Assert - {}: Object is not null", message);
    }

    public void softAssertNull(Object object, String message) {
        softAssert.assertNull(object, message);
        logger.info("Soft Assert - {}: Object is null", message);
    }

    public void assertAllSoftAssertions() {
        try {
            softAssert.assertAll();
            logger.info("All soft assertions passed");
        } catch (AssertionError e) {
            logger.error("Soft assertions failed: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * Wait utilities
     */
    public void waitForSeconds(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
            logger.debug("Waited for {} seconds", seconds);
        } catch (InterruptedException e) {
            logger.warn("Wait interrupted: {}", e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    public void waitForMilliseconds(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
            logger.debug("Waited for {} milliseconds", milliseconds);
        } catch (InterruptedException e) {
            logger.warn("Wait interrupted: {}", e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Allure reporting utilities
     */
    public void attachFailureDetailsToAllure(ITestResult result) {
        attachTestDetails(result);
        attachStackTrace(result.getThrowable());
    }

    // create test details for logging
    public String attachTestDetails(ITestResult result) {
        StringBuilder details = new StringBuilder();
        details.append("Test Class: ").append(result.getTestClass().getName()).append("\n");
        details.append("Test Method: ").append(result.getMethod().getMethodName()).append("\n");
        details.append("Test Status: ").append(getTestStatus(result.getStatus())).append("\n");
        details.append("Start Time: ").append(new java.util.Date(result.getStartMillis())).append("\n");
        details.append("End Time: ").append(new java.util.Date(result.getEndMillis())).append("\n");
        details.append("Duration: ").append(result.getEndMillis() - result.getStartMillis()).append("ms\n");
        
        if (result.getParameters().length > 0) {
            details.append("Parameters: ");
            for (Object param : result.getParameters()) {
                details.append(param).append(" ");
            }
            details.append("\n");
        }
        
        return details.toString();
    }

    // extract stack trace info
    public String attachStackTrace(Throwable throwable) {
        if (throwable == null) {
            return "No stack trace available";
        }
        
        StringBuilder stackTrace = new StringBuilder();
        stackTrace.append("Exception: ").append(throwable.getClass().getName()).append("\n");
        stackTrace.append("Message: ").append(throwable.getMessage()).append("\n");
        stackTrace.append("Stack Trace:\n");
        
        for (StackTraceElement element : throwable.getStackTrace()) {
            stackTrace.append(element.toString()).append("\n");
        }
        
        if (throwable.getCause() != null) {
            stackTrace.append("\nCaused by:\n");
            stackTrace.append(attachStackTrace(throwable.getCause()));
        }
        
        return stackTrace.toString();
    }

    // custom log attachment
    public String attachCustomLog(String logContent) {
        return logContent;
    }

    private String getTestStatus(int status) {
        switch (status) {
            case ITestResult.SUCCESS:
                return "PASSED";
            case ITestResult.FAILURE:
                return "FAILED";
            case ITestResult.SKIP:
                return "SKIPPED";
            default:
                return "UNKNOWN";
        }
    }

    /**
     * String utilities
     */
    public boolean isNullOrEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    public String removeSpecialCharacters(String str) {
        if (str == null) {
            return null;
        }
        return str.replaceAll("[^a-zA-Z0-9]", "");
    }

    public String formatToUpperCase(String str) {
        return str != null ? str.toUpperCase() : null;
    }

    public String formatToLowerCase(String str) {
        return str != null ? str.toLowerCase() : null;
    }

    /**
     * Validation utilities
     */
    public boolean isValidEmail(String email) {
        if (isNullOrEmpty(email)) {
            return false;
        }
        return email.matches("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");
    }

    public boolean isValidPhoneNumber(String phone) {
        if (isNullOrEmpty(phone)) {
            return false;
        }
        return phone.matches("^\\+?[1-9]\\d{1,14}$");
    }

    /**
     * Current timestamp utility
     */
    public String getCurrentTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public String getCurrentTimestamp(String pattern) {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(pattern));
    }
}
