# ExtentReports Integration Guide

## 🎯 Overview

Your backend automation framework includes comprehensive **ExtentReports** integration. This provides beautiful, detailed HTML reports with rich visualizations and comprehensive test execution data.

## ✨ Features

### 📊 **Rich HTML Reports**
- Beautiful, responsive HTML reports with modern UI
- Real-time test execution tracking
- Interactive charts and graphs
- Mobile-friendly design

### 🔧 **Comprehensive Test Data**
- Test execution timeline
- API request/response details
- Database query information
- Exception stack traces
- Custom attributes and metadata

### 🎨 **Visual Elements**
- Screenshots (configurable)
- API request/response formatting
- Color-coded test statuses
- Interactive test steps
- Category and author tracking

### 📈 **Analytics**
- Test execution statistics
- Performance metrics
- Historical trends
- Environment information

## 🚀 Quick Start

### 1. **Automatic Integration**
ExtentReports is automatically integrated into your existing test framework. No additional setup required!

```java
// Your existing test classes work seamlessly
@Test(groups = {"smoke", "user"})
@Description("Test user creation with ExtentReports")
public void testCreateUser() {
    // ExtentReports automatically tracks this test
    extentLogInfo("Starting user creation test");
    
    User user = userDataProvider.getValidUser();
    extentAttachApiRequest("/users", "POST", JsonUtils.toJson(user));
    
    Response response = apiClient.post("/users", user, null);
    
    extentAttachApiResponse(response.getStatusCode(), 
                           response.getBody().asString(), 
                           response.getTime());
    
    extentLogPass("User created successfully");
}
```

### 2. **Enhanced Logging**
Use ExtentReports-specific logging methods in your tests:

```java
// Info logging
extentLogInfo("Setting up test data");

// Success logging
extentLogPass("API call successful");

// Failure logging
extentLogFail("Validation failed", exception);

// Warning logging
extentLogWarning("Response time exceeded threshold");

// API details
extentAttachApiRequest(endpoint, method, requestBody);
extentAttachApiResponse(statusCode, responseBody, responseTime);

// Database information
extentAttachDatabaseQuery(query, result);

// Custom attributes
extentAddCustomAttribute("Test Environment", "QA");
```

## 📁 Report Locations

### **Generated Reports**
```
target/extent-reports/
├── ExtentSpark.html          # Main HTML report
├── ExtentAvent.html          # Alternative report format
└── screenshots/              # Test screenshots (if enabled)
```

### **Configuration Files**
```
src/test/resources/
├── extent.properties                    # Main configuration
├── config/extent-config.xml            # UI configuration
└── config/application-extent.properties # Framework-specific settings
```

## ⚙️ Configuration

### **Basic Configuration (extent.properties)**
```properties
# Report output
extent.reporter.spark.out=target/extent-reports/ExtentSpark.html

# Theme and appearance
extent.theme=standard
extent.report.name=Backend Automation Test Report
extent.report.title=API Test Execution Report

# Environment info
extent.system.info.environment=${environment}
extent.system.info.browser=API Testing (RestAssured)
```

### **Advanced Configuration (application-extent.properties)**
```properties
# Enable/disable ExtentReports
extent.reports.enabled=true

# Report settings
extent.reports.theme=STANDARD
extent.reports.timeline.enabled=true
extent.reports.auto.refresh=0

# Screenshot settings
extent.reports.screenshot.on.failure=true
extent.reports.screenshot.on.pass=false

# Display options
extent.reports.author.display=true
extent.reports.category.display=true
extent.reports.execution.time.display=true
```

## 🎨 Report Customization

### **Custom CSS and JavaScript**
The framework supports custom styling through the configuration XML:

```xml
<!-- Custom CSS -->
<styles>
    <![CDATA[
        .custom-class { 
            background-color: #f0f8ff;
            padding: 10px;
        }
    ]]>
</styles>

<!-- Custom JavaScript -->
<scripts>
    <![CDATA[
        $(document).ready(function() {
            // Custom functionality
        });
    ]]>
</scripts>
```

### **Test Annotations for Rich Reports**
Enhance your reports with annotations:

```java
@Test(groups = {"smoke", "user"}, description = "Verify user creation endpoint")
@Epic("User Management")
@Feature("User Registration")
@Owner("Test Team")
@Severity(SeverityLevel.CRITICAL)
public void testCreateUser(User testUser) {
    // Test implementation
}
```

## 📊 Report Features

### **Dashboard View**
- Test execution summary
- Pass/Fail statistics
- Environment information
- Execution timeline

### **Test Details**
- Step-by-step execution
- API request/response data
- Database query results
- Exception details
- Execution time

### **Categories and Tags**
- Group tests by functionality
- Filter by test categories
- Author-wise test tracking
- Device/environment grouping

### **Timeline View**
- Chronological test execution
- Parallel execution visualization
- Performance bottlenecks
- Real-time updates (optional)

## 🚀 Running Tests with ExtentReports

### **Maven Commands**
```bash
# Run tests with ExtentReports
mvn clean test

# Run specific test groups
mvn test -Dgroups=smoke

# Run with custom properties
mvn test -Dextent.reports.enabled=true
```

### **Generated Output**
After test execution, reports are available at:
- **HTML Report**: `target/extent-reports/ExtentSpark.html`
- **Open in browser**: Double-click the HTML file
- **CI/CD Integration**: Reports can be archived and displayed in build systems

## 🔧 Best Practices

### **1. Structured Logging**
```java
@Test
public void testUserWorkflow() {
    extentLogInfo("=== Starting User Registration Workflow ===");
    
    extentLogInfo("Step 1: Create user account");
    // Implementation
    extentLogPass("User account created successfully");
    
    extentLogInfo("Step 2: Verify user data");
    // Implementation
    extentLogPass("User data verified");
    
    extentLogInfo("=== Workflow completed successfully ===");
}
```

### **2. API Testing Integration**
```java
@Test
public void testApiEndpoint() {
    String endpoint = "/api/users";
    User requestData = createTestUser();
    
    // Log request details
    extentAttachApiRequest(endpoint, "POST", JsonUtils.toJson(requestData));
    
    Response response = apiClient.post(endpoint, requestData, null);
    
    // Log response details
    extentAttachApiResponse(
        response.getStatusCode(),
        response.getBody().asString(),
        response.getTime()
    );
    
    // Validation with logging
    if (response.getStatusCode() == 201) {
        extentLogPass("API call successful - User created");
    } else {
        extentLogFail("API call failed - Status: " + response.getStatusCode());
    }
}
```

### **3. Database Integration**
```java
@Test
public void testDatabaseConsistency() {
    String userId = "12345";
    
    // Database query
    String query = "SELECT * FROM users WHERE id = ?";
    String result = databaseService.executeQuery(query, userId);
    
    // Log database interaction
    extentAttachDatabaseQuery(query, result);
    
    if (result != null) {
        extentLogPass("Database query successful");
    } else {
        extentLogFail("Database query returned no results");
    }
}
```

### **4. Exception Handling**
```java
@Test
public void testWithExceptionHandling() {
    try {
        // Test implementation
        extentLogPass("Test executed successfully");
    } catch (Exception e) {
        extentLogFail("Test failed with exception", e);
        throw e; // Re-throw for TestNG handling
    }
}
```

## 📈 CI/CD Integration

### **Jenkins Pipeline**
```groovy
pipeline {
    stages {
        stage('Test') {
            steps {
                sh 'mvn clean test'
            }
            post {
                always {
                    publishHTML([
                        allowMissing: false,
                        alwaysLinkToLastBuild: true,
                        keepAll: true,
                        reportDir: 'target/extent-reports',
                        reportFiles: 'ExtentSpark.html',
                        reportName: 'ExtentReports'
                    ])
                }
            }
        }
    }
}
```

### **GitHub Actions**
```yaml
- name: Run Tests
  run: mvn clean test

- name: Upload ExtentReports
  uses: actions/upload-artifact@v3
  if: always()
  with:
    name: extent-reports
    path: target/extent-reports/
```

## 🔍 Troubleshooting

### **Common Issues**

**1. Reports not generating**
- Check `extent.reports.enabled=true` in configuration
- Verify output directory permissions
- Ensure tests are running through TestNG

**2. Missing test details**
- Verify ExtentManager initialization
- Check TestListener is included in TestNG XML
- Ensure BaseTest is being extended

**3. Configuration not loading**
- Verify XML configuration file path
- Check property file syntax
- Validate file permissions

### **Debug Mode**
Enable debug logging to troubleshoot issues:
```properties
# In application.properties
logging.level.com.automation.utils.ExtentManager=DEBUG
```

## 📞 Support

### **Framework Components**
- **ExtentManager**: Core reporting utility
- **BaseTest**: Automatic integration
- **TestListener**: Lifecycle management
- **Configuration**: Customizable settings

### **Documentation**
- Configuration examples in `src/test/resources/config/`
- Sample tests in `src/test/java/com/automation/integration/`
- Template files for custom styling

---

## 🎉 Quick Reference

### **Most Used Methods**
```java
// Logging
extentLogInfo("Information message");
extentLogPass("Success message");
extentLogFail("Failure message");
extentLogWarning("Warning message");

// API Integration
extentAttachApiRequest(endpoint, method, body);
extentAttachApiResponse(statusCode, body, time);

// Database Integration
extentAttachDatabaseQuery(query, result);

// Custom Data
extentAddCustomAttribute(name, value);
```

### **Configuration Locations**
- `src/test/resources/extent.properties`
- `src/test/resources/config/extent-config.xml`
- `src/test/resources/config/application-extent.properties`

### **Report Output**
- Main Report: `target/extent-reports/ExtentSpark.html`
- View in browser after test execution

---

**Your ExtentReports integration is now complete and ready for production use!** 🚀
