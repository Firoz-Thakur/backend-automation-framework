package com.automation.utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.automation.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * ExtentReports utility class for managing test reporting
 */
public class ExtentManager {
    private static final Logger logger = LoggerFactory.getLogger(ExtentManager.class);
    private static ExtentReports extent;
    private static ExtentSparkReporter sparkReporter;
    private static final Map<String, ExtentTest> testMap = new HashMap<>();
    private static final ThreadLocal<ExtentTest> extentTest = new ThreadLocal<>();
    
    private static final String REPORTS_DIR = "target/extent-reports";
    private static final String SPARK_REPORT_NAME = "ExtentSpark.html";
    private static final String CONFIG_FILE = "src/test/resources/config/extent-config.xml";

    /**
     * Initialize ExtentReports
     */
    public static synchronized void initializeExtent() {
        if (extent == null) {
            try {
                createReportsDirectory();
                setupSparkReporter();
                setupExtentReports();
                logger.info("ExtentReports initialized successfully");
            } catch (Exception e) {
                logger.error("Failed to initialize ExtentReports: {}", e.getMessage(), e);
                throw new RuntimeException("ExtentReports initialization failed", e);
            }
        }
    }

    /**
     * Create reports directory if it doesn't exist
     */
    private static void createReportsDirectory() {
        File reportsDir = new File(REPORTS_DIR);
        if (!reportsDir.exists()) {
            boolean created = reportsDir.mkdirs();
            if (created) {
                logger.info("Created reports directory: {}", REPORTS_DIR);
            } else {
                logger.warn("Failed to create reports directory: {}", REPORTS_DIR);
            }
        }
    }

    /**
     * Setup Spark reporter
     */
    private static void setupSparkReporter() {
        String reportPath = REPORTS_DIR + "/" + SPARK_REPORT_NAME;
        sparkReporter = new ExtentSparkReporter(reportPath);
        
        // Configure reporter from XML file if exists, otherwise use default config
        File configFile = new File(CONFIG_FILE);
        if (configFile.exists()) {
            try {
                sparkReporter.loadXMLConfig(CONFIG_FILE);
                logger.info("Loaded Extent Reports configuration from: {}", CONFIG_FILE);
            } catch (Exception e) {
                logger.warn("Failed to load config file, using default configuration: {}", e.getMessage());
                setDefaultSparkConfiguration();
            }
        } else {
            logger.info("Config file not found, using default configuration");
            setDefaultSparkConfiguration();
        }
    }

    /**
     * Set default Spark reporter configuration
     */
    private static void setDefaultSparkConfiguration() {
        sparkReporter.config().setTheme(Theme.STANDARD);
        sparkReporter.config().setDocumentTitle("Backend Automation Test Report");
        sparkReporter.config().setReportName("API Test Execution Report");
        sparkReporter.config().setTimeStampFormat("MMM dd, yyyy HH:mm:ss");
        sparkReporter.config().setEncoding("UTF-8");
        sparkReporter.config().setJs("$(document).ready(function() { $('.collapsible').collapsible(); });");
        sparkReporter.config().setCss(".test-item { margin-bottom: 10px; }");
    }

    /**
     * Setup ExtentReports with system information
     */
    private static void setupExtentReports() {
        extent = new ExtentReports();
        extent.attachReporter(sparkReporter);
        
        // Add system information
        ConfigManager configManager = ConfigManager.getInstance();
        extent.setSystemInfo("Application URL", configManager.getBaseUrl());
        extent.setSystemInfo("Environment", configManager.getEnvironment().toString());
        extent.setSystemInfo("User", System.getProperty("user.name"));
        extent.setSystemInfo("OS", System.getProperty("os.name"));
        extent.setSystemInfo("Java Version", System.getProperty("java.version"));
        extent.setSystemInfo("Browser", "API Testing (RestAssured)");
        extent.setSystemInfo("Test Framework", "TestNG");
        extent.setSystemInfo("Report Generated", getCurrentTimestamp());
    }

    /**
     * Create a new test in the report
     */
    public static synchronized ExtentTest createTest(String testName, String description) {
        if (extent == null) {
            initializeExtent();
        }
        ExtentTest test = extent.createTest(testName, description);
        testMap.put(testName, test);
        extentTest.set(test);
        logger.debug("Created ExtentTest: {}", testName);
        return test;
    }

    /**
     * Create a new test with category
     */
    public static synchronized ExtentTest createTest(String testName, String description, String category) {
        ExtentTest test = createTest(testName, description);
        test.assignCategory(category);
        return test;
    }

    /**
     * Get the current test from ThreadLocal
     */
    public static ExtentTest getCurrentTest() {
        return extentTest.get();
    }

    /**
     * Get test by name
     */
    public static ExtentTest getTest(String testName) {
        return testMap.get(testName);
    }

    /**
     * Log info message to current test
     */
    public static void logInfo(String message) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.INFO, message);
        }
        logger.info(message);
    }

    /**
     * Log pass message to current test
     */
    public static void logPass(String message) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.PASS, message);
        }
        logger.info("PASS: {}", message);
    }

    /**
     * Log fail message to current test
     */
    public static void logFail(String message) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.FAIL, message);
        }
        logger.error("FAIL: {}", message);
    }

    /**
     * Log fail message with exception to current test
     */
    public static void logFail(String message, Throwable throwable) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.FAIL, message + ": " + throwable.getMessage());
            test.log(Status.FAIL, throwable);
        }
        logger.error("FAIL: {}", message, throwable);
    }

    /**
     * Log warning message to current test
     */
    public static void logWarning(String message) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.WARNING, message);
        }
        logger.warn("WARNING: {}", message);
    }

    /**
     * Log skip message to current test
     */
    public static void logSkip(String message) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.SKIP, message);
        }
        logger.info("SKIP: {}", message);
    }

    /**
     * Add step to current test
     */
    public static void addStep(String stepName, String stepDescription) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            ExtentTest step = test.createNode(stepName, stepDescription);
            step.log(Status.INFO, stepDescription);
        }
    }

    /**
     * Attach API request details
     */
    public static void attachApiRequest(String endpoint, String method, String requestBody) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.INFO, String.format("<b>API Request:</b><br>" +
                    "<b>Endpoint:</b> %s<br>" +
                    "<b>Method:</b> %s<br>" +
                    "<b>Request Body:</b><br><pre>%s</pre>", 
                    endpoint, method, requestBody != null ? requestBody : "No body"));
        }
    }

    /**
     * Attach API response details
     */
    public static void attachApiResponse(int statusCode, String responseBody, long responseTime) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.INFO, String.format("<b>API Response:</b><br>" +
                    "<b>Status Code:</b> %s<br>" +
                    "<b>Response Time:</b> %s ms<br>" +
                    "<b>Response Body:</b><br><pre>%s</pre>", 
                    statusCode, responseTime, responseBody != null ? responseBody : "No response body"));
        }
    }

    /**
     * Attach database query details
     */
    public static void attachDatabaseQuery(String query, String result) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.INFO, String.format("<b>Database Query:</b><br>" +
                    "<b>Query:</b><br><pre>%s</pre><br>" +
                    "<b>Result:</b><br><pre>%s</pre>", 
                    query, result != null ? result : "No result"));
        }
    }

    /**
     * Set test status
     */
    public static void setTestStatus(Status status, String message) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(status, message);
        }
    }

    /**
     * Flush the report
     */
    public static synchronized void flushReports() {
        if (extent != null) {
            extent.flush();
            logger.info("ExtentReports flushed successfully");
            logger.info("Report location: {}/{}", new File("").getAbsolutePath(), REPORTS_DIR + "/" + SPARK_REPORT_NAME);
        }
    }

    /**
     * End current test
     */
    public static void endTest() {
        extentTest.remove();
    }

    /**
     * Get current timestamp
     */
    private static String getCurrentTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss"));
    }

    /**
     * Add author information to current test
     */
    public static void addAuthor(String authorName) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.assignAuthor(authorName);
        }
    }

    /**
     * Add device information to current test
     */
    public static void addDevice(String deviceName) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.assignDevice(deviceName);
        }
    }

    /**
     * Add custom attribute to current test
     */
    public static void addCustomAttribute(String name, String value) {
        ExtentTest test = getCurrentTest();
        if (test != null) {
            test.log(Status.INFO, String.format("<b>%s:</b> %s", name, value));
        }
    }

    /**
     * Generate unique test name with timestamp
     */
    public static String generateUniqueTestName(String baseName) {
        return baseName + "_" + System.currentTimeMillis();
    }
}
