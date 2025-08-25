package com.automation.base;

import com.automation.utils.ExtentManager;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.ISuite;
import org.testng.ISuiteListener;

/**
 * TestNG listener for handling test lifecycle events with Allure and ExtentReports integration
 */
public class TestListener implements ITestListener, ISuiteListener {
    private static final Logger logger = LoggerFactory.getLogger(TestListener.class);

    @Override
    public void onStart(ISuite suite) {
        logger.info("Test Suite Started: {}", suite.getName());
        // Initialize ExtentReports at suite level
        ExtentManager.initializeExtent();
        ExtentManager.logInfo("Test Suite Started: " + suite.getName());
    }

    @Override
    public void onFinish(ISuite suite) {
        logger.info("Test Suite Finished: {}", suite.getName());
        ExtentManager.logInfo("Test Suite Finished: " + suite.getName());
        // Flush reports at the end of suite
        ExtentManager.flushReports();
    }

    @Override
    public void onTestStart(ITestResult result) {
        String testName = result.getTestClass().getName() + "." + result.getMethod().getMethodName();
        logger.info("Test Started: {}", testName);
        
        // ExtentTest is already created in BaseTest setupMethod, 
        // but we can add additional logging here if needed
        ExtentManager.logInfo("Test execution started for: " + testName);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        String testName = result.getTestClass().getName() + "." + result.getMethod().getMethodName();
        logger.info("Test Passed: {}", testName);
        
        // Additional ExtentReports logging for test success
        long executionTime = result.getEndMillis() - result.getStartMillis();
        ExtentManager.logPass("Test completed successfully in " + executionTime + "ms");
        ExtentManager.addCustomAttribute("Final Status", "PASSED");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        String testName = result.getTestClass().getName() + "." + result.getMethod().getMethodName();
        logger.error("Test Failed: {}", testName);
        
        // Attach failure details to Allure report
        attachFailureDetails(result);
        
        // Additional ExtentReports logging for test failure
        ExtentManager.logFail("Test failed: " + result.getThrowable().getMessage(), result.getThrowable());
        ExtentManager.addCustomAttribute("Final Status", "FAILED");
        ExtentManager.addCustomAttribute("Failure Reason", result.getThrowable().getMessage());
        
        // Attach detailed failure information
        attachFailureDetailsToExtent(result);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        String testName = result.getTestClass().getName() + "." + result.getMethod().getMethodName();
        logger.warn("Test Skipped: {}", testName);
        
        // Additional ExtentReports logging for test skip
        String skipReason = result.getThrowable() != null ? 
                          result.getThrowable().getMessage() : "Test was skipped";
        ExtentManager.logSkip("Test skipped: " + skipReason);
        ExtentManager.addCustomAttribute("Final Status", "SKIPPED");
        ExtentManager.addCustomAttribute("Skip Reason", skipReason);
    }

    // gather failure details for logging
    private String attachFailureDetails(ITestResult result) {
        StringBuilder details = new StringBuilder();
        details.append("Test Class: ").append(result.getTestClass().getName()).append("\n");
        details.append("Test Method: ").append(result.getMethod().getMethodName()).append("\n");
        details.append("Failure Reason: ").append(result.getThrowable().getMessage()).append("\n");
        details.append("Stack Trace: ").append(getStackTrace(result.getThrowable()));
        
        return details.toString();
    }

    private String getStackTrace(Throwable throwable) {
        StringBuilder stackTrace = new StringBuilder();
        for (StackTraceElement element : throwable.getStackTrace()) {
            stackTrace.append(element.toString()).append("\n");
        }
        return stackTrace.toString();
    }

    /**
     * Attach failure details to ExtentReports
     */
    private void attachFailureDetailsToExtent(ITestResult result) {
        try {
            StringBuilder details = new StringBuilder();
            details.append("<b>Test Class:</b> ").append(result.getTestClass().getName()).append("<br>");
            details.append("<b>Test Method:</b> ").append(result.getMethod().getMethodName()).append("<br>");
            details.append("<b>Failure Reason:</b> ").append(result.getThrowable().getMessage()).append("<br>");
            details.append("<b>Execution Time:</b> ").append(result.getEndMillis() - result.getStartMillis()).append(" ms<br>");
            details.append("<b>Stack Trace:</b><br><pre>").append(getStackTrace(result.getThrowable())).append("</pre>");
            
            // Log to ExtentReports with detailed failure information
            ExtentManager.logFail(details.toString());
            
        } catch (Exception e) {
            logger.error("Error while attaching failure details to ExtentReports: {}", e.getMessage());
        }
    }

    /**
     * Utility method to get test method name
     */
    private String getFullTestName(ITestResult result) {
        return result.getTestClass().getName() + "." + result.getMethod().getMethodName();
    }

    /**
     * Utility method to format execution time
     */
    private String formatExecutionTime(long milliseconds) {
        if (milliseconds < 1000) {
            return milliseconds + "ms";
        } else if (milliseconds < 60000) {
            return String.format("%.2fs", milliseconds / 1000.0);
        } else {
            long minutes = milliseconds / 60000;
            long seconds = (milliseconds % 60000) / 1000;
            return String.format("%dm %ds", minutes, seconds);
        }
    }
}
