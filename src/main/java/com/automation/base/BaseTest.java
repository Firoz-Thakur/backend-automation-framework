package com.automation.base;

import com.automation.api.ApiClientImpl;
import com.automation.config.ConfigManager;
import com.automation.database.DatabaseServiceImpl;
import com.automation.interfaces.ApiClient;
import com.automation.interfaces.DatabaseService;
import com.automation.services.ResponseValidatorImpl;
import com.automation.utils.TestUtils;
import com.automation.utils.ExtentManager;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.*;
import org.testng.asserts.SoftAssert;

import java.lang.reflect.Method;

/**
 * Base test class providing common functionality for all test classes
 */
public abstract class BaseTest {
    protected static final Logger logger = LoggerFactory.getLogger(BaseTest.class);
    protected static ConfigManager configManager;
    protected static ApiClient apiClient;
    protected static DatabaseService databaseService;
    protected static ResponseValidatorImpl responseValidator;
    protected static TestUtils testUtils;
    protected SoftAssert softAssert;
    protected ExtentTest extentTest;

    @BeforeSuite(alwaysRun = true)
    public void setupSuite() {
        logger.info("Starting test suite setup");
        
        // TODO: maybe add some config validation here later
        ExtentManager.initializeExtent();
        ExtentManager.logInfo("Test suite setup started");
        
        configManager = ConfigManager.getInstance();
        apiClient = new ApiClientImpl(configManager.getBaseUrl());
        
        // hmm, should probably make this configurable through env vars too
        if (configManager.isDatabaseEnabled()) {
            databaseService = new DatabaseServiceImpl();
            responseValidator = new ResponseValidatorImpl(databaseService);
        } else {
            logger.info("Database service disabled for API-only testing");
            responseValidator = new ResponseValidatorImpl(null);
        }
        testUtils = new TestUtils();
        
        logger.info("Test suite setup completed");
        ExtentManager.logInfo("Test suite setup completed successfully");
    }

    @BeforeClass(alwaysRun = true)

    public void setupClass() {
        logger.info("Setting up test class: {}", this.getClass().getSimpleName());
        setupTestClass();
    }

    @BeforeMethod(alwaysRun = true)

    public void setupMethod(Method method) {
        String testName = this.getClass().getSimpleName() + "." + method.getName();
        logger.info("Starting test method: {}", testName);
        
        // Create ExtentTest for this method
        String testDescription = getTestDescription(method);
        String testCategory = getTestCategory(method);
        
        if (testCategory != null && !testCategory.isEmpty()) {
            extentTest = ExtentManager.createTest(testName, testDescription, testCategory);
        } else {
            extentTest = ExtentManager.createTest(testName, testDescription);
        }
        
        // Add author information if available
        String author = getTestAuthor(method);
        if (author != null && !author.isEmpty()) {
            ExtentManager.addAuthor(author);
        }
        
        ExtentManager.logInfo("Test method setup started: " + testName);
        softAssert = new SoftAssert();
        setupTestMethod(method);
    }

    @AfterMethod(alwaysRun = true)

    public void teardownMethod(ITestResult result, Method method) {
        String testName = this.getClass().getSimpleName() + "." + method.getName();
        
        if (result.getStatus() == ITestResult.FAILURE) {
            logger.error("Test method failed: {}", testName);
            ExtentManager.logFail("Test failed: " + result.getThrowable().getMessage(), result.getThrowable());
            handleTestFailure(result);
        } else if (result.getStatus() == ITestResult.SUCCESS) {
            logger.info("Test method passed: {}", testName);
            ExtentManager.logPass("Test passed successfully");
        } else if (result.getStatus() == ITestResult.SKIP) {
            logger.warn("Test method skipped: {}", testName);
            ExtentManager.logSkip("Test was skipped");
        }
        
        // Add execution time to report
        long executionTime = result.getEndMillis() - result.getStartMillis();
        ExtentManager.addCustomAttribute("Execution Time", executionTime + " ms");
        
        cleanupTestMethod(method);
        ExtentManager.endTest();
    }

    @AfterClass(alwaysRun = true)

    public void teardownClass() {
        logger.info("Cleaning up test class: {}", this.getClass().getSimpleName());
        cleanupTestClass();
    }

    @AfterSuite(alwaysRun = true)

    public void teardownSuite() {
        logger.info("Starting test suite cleanup");
        ExtentManager.logInfo("Test suite cleanup started");
        
        if (databaseService != null) {
            databaseService.closeConnection();
        }
        cleanupTestSuite();
        
        // Flush ExtentReports
        ExtentManager.flushReports();
        
        logger.info("Test suite cleanup completed");
        ExtentManager.logInfo("Test suite cleanup completed successfully");
    }

    /**
     * Abstract methods to be implemented by child classes
     */
    protected abstract void setupTestClass();
    protected abstract void setupTestMethod(Method method);
    protected abstract void cleanupTestMethod(Method method);
    protected abstract void cleanupTestClass();

    /**
     * Hook methods with default implementations
     */
    protected void cleanupTestSuite() {
        // Default implementation - can be overridden
    }

    protected void handleTestFailure(ITestResult result) {
        // Capture screenshots, logs, etc. on failure
        logger.error("Test failed: {}", result.getThrowable().getMessage());
        
        // Add failure attachments to Allure report
        if (configManager.isAllureReportEnabled()) {
            testUtils.attachFailureDetailsToAllure(result);
        }
    }

    /**
     * Utility methods for common test operations
     */
    // simple wait method - probably should add timeout handling later
    protected void waitForSeconds(int seconds) {
        try {
            Thread.sleep(seconds * 1000);
        } catch (InterruptedException e) {
            logger.warn("Sleep interrupted: {}", e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    // quick test data generator - works for now
    protected String generateRandomTestData(String prefix) {
        return testUtils.generateRandomString(prefix);
    }

    protected void logTestStep(String message) {
        logger.info("Test Step: {}", message);
        ExtentManager.addStep("Test Step", message);
    }

    protected void logTestStep(String template, Object... args) {
        String message = String.format(template, args);
        logger.info("Test Step: {}", message);
        ExtentManager.addStep("Test Step", message);
    }

    /**
     * Common assertion methods
     */
    protected void softAssertEquals(Object actual, Object expected, String message) {
        testUtils.softAssertEquals(actual, expected, message);
    }

    protected void softAssertTrue(boolean condition, String message) {
        testUtils.softAssertTrue(condition, message);
    }

    protected void assertAllSoftAssertions() {
        testUtils.assertAllSoftAssertions();
    }

    protected void softAssertNotNull(Object actual, String message) {
        if (softAssert != null) {
            softAssert.assertNotNull(actual, message);
        }
    }

    /**
     * Helper methods for ExtentReports integration
     */
    private String getTestDescription(Method method) {
        // Try to get description from TestNG annotations
        org.testng.annotations.Test testAnnotation = method.getAnnotation(org.testng.annotations.Test.class);
        if (testAnnotation != null && !testAnnotation.description().isEmpty()) {
            return testAnnotation.description();
        }
        
        // Note: Allure annotations removed - using TestNG only
        
        // Default description
        return "Test method: " + method.getName();
    }
    
    private String getTestCategory(Method method) {
        // Try to get category/groups from TestNG annotations
        org.testng.annotations.Test testAnnotation = method.getAnnotation(org.testng.annotations.Test.class);
        if (testAnnotation != null && testAnnotation.groups().length > 0) {
            return String.join(", ", testAnnotation.groups());
        }
        
        // Note: Using TestNG groups for categorization
        
        return this.getClass().getSimpleName();
    }
    
    private String getTestAuthor(Method method) {
        // Using system property for author info
        
        return System.getProperty("user.name", "Unknown");
    }

    /**
     * Extent Reports specific utility methods
     */
    protected void extentLogInfo(String message) {
        ExtentManager.logInfo(message);
    }
    
    protected void extentLogPass(String message) {
        ExtentManager.logPass(message);
    }
    
    protected void extentLogFail(String message) {
        ExtentManager.logFail(message);
    }
    
    protected void extentLogFail(String message, Throwable throwable) {
        ExtentManager.logFail(message, throwable);
    }
    
    protected void extentLogWarning(String message) {
        ExtentManager.logWarning(message);
    }
    
    protected void extentLogSkip(String message) {
        ExtentManager.logSkip(message);
    }
    
    protected void extentAttachApiRequest(String endpoint, String method, String requestBody) {
        ExtentManager.attachApiRequest(endpoint, method, requestBody);
    }
    
    protected void extentAttachApiResponse(int statusCode, String responseBody, long responseTime) {
        ExtentManager.attachApiResponse(statusCode, responseBody, responseTime);
    }
    
    protected void extentAttachDatabaseQuery(String query, String result) {
        ExtentManager.attachDatabaseQuery(query, result);
    }
    
    protected void extentAddCustomAttribute(String name, String value) {
        ExtentManager.addCustomAttribute(name, value);
    }
}
