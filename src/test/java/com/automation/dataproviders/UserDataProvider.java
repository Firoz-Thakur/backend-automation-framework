package com.automation.dataproviders;

import com.automation.dto.User;
import com.automation.interfaces.TestDataProvider;
import com.automation.utils.TestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.DataProvider;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Data provider for User-related test data
 */
public class UserDataProvider implements TestDataProvider {
    private static final Logger logger = LoggerFactory.getLogger(UserDataProvider.class);
    private final TestUtils testUtils;

    public UserDataProvider() {
        this.testUtils = new TestUtils();
    }

    @Override
    @DataProvider(name = "validUserData", parallel = true)
    public Object[][] getUserTestData() {
        logger.info("Generating user test data");
        
        return new Object[][]{
            {createValidUser("john.doe", "john.doe@example.com", "John", "Doe")},
            {createValidUser("jane.smith", "jane.smith@example.com", "Jane", "Smith")},
            {createValidUser("bob.wilson", "bob.wilson@example.com", "Bob", "Wilson")},
            {createValidUser("alice.brown", "alice.brown@example.com", "Alice", "Brown")},
            {createValidUser("charlie.davis", "charlie.davis@example.com", "Charlie", "Davis")}
        };
    }

    @DataProvider(name = "invalidUserData", parallel = true)
    public Object[][] getInvalidTestData() {
        logger.info("Generating invalid user test data");
        
        return new Object[][]{
            // Invalid email formats
            {createInvalidUser("user1", "invalid-email", "Test", "User", "Invalid email format")},
            {createInvalidUser("user2", "user@", "Test", "User", "Incomplete email")},
            {createInvalidUser("user3", "@domain.com", "Test", "User", "Missing username in email")},
            
            // Empty/null fields
            {createInvalidUser("", "user@example.com", "Test", "User", "Empty username")},
            {createInvalidUser("user4", "", "Test", "User", "Empty email")},
            {createInvalidUser("user5", "user@example.com", "", "User", "Empty first name")},
            {createInvalidUser("user6", "user@example.com", "Test", "", "Empty last name")},
            
            // Special characters in names
            {createInvalidUser("user7", "user@example.com", "Test@123", "User", "Special chars in first name")},
            {createInvalidUser("user8", "user@example.com", "Test", "User#456", "Special chars in last name")}
        };
    }

    @DataProvider(name = "userUpdateData", parallel = true)
    public Object[][] getUserUpdateData() {
        logger.info("Generating user update test data");
        
        return new Object[][]{
            {1L, createUpdateUser("Updated First Name", null, null)},
            {2L, createUpdateUser(null, "Updated Last Name", null)},
            {3L, createUpdateUser(null, null, "updated.email@example.com")},
            {4L, createUpdateUser("New First", "New Last", "new.email@example.com")},
            {5L, createUpdateUser("Final", "User", "final.user@example.com")}
        };
    }

    @DataProvider(name = "bulkUserData", parallel = false)
    public Object[][] getBulkUserData() {
        logger.info("Generating bulk user test data");
        
        Object[][] users = new Object[10][1];
        for (int i = 0; i < 10; i++) {
            users[i][0] = createValidUser(
                testUtils.generateRandomString("bulk_user"),
                testUtils.generateRandomEmail(),
                "BulkFirst" + i,
                "BulkLast" + i
            );
        }
        return users;
    }

    @Override
    public Object[][] getProductTestData() {
        // Delegate to ProductDataProvider if needed
        return new Object[0][0];
    }

    @Override
    public Object[][] getOrderTestData() {
        // Delegate to OrderDataProvider if needed
        return new Object[0][0];
    }

    @Override
    public Object[][] getTestDataFromFile(String fileName) {
        // Implementation for reading from files (CSV, JSON, Excel)
        logger.info("Loading test data from file: {}", fileName);
        // This would typically parse the file and return data
        return new Object[0][0];
    }

    @Override
    public Object[][] getTestDataFromDatabase(String query) {
        // Implementation for reading from database
        logger.info("Loading test data from database query: {}", query);
        // This would typically execute the query and return data
        return new Object[0][0];
    }

    /**
     * Helper methods for creating test data
     */
    private User createValidUser(String username, String email, String firstName, String lastName) {
        return User.builder()
                .username(username)
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .phone(testUtils.generateRandomPhoneNumber())
                .address(createAddress())
                .dateOfBirth("1990-01-01")
                .isActive(true)
                .roles(Arrays.asList("USER", "CUSTOMER"))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private User createInvalidUser(String username, String email, String firstName, String lastName, String description) {
        User user = User.builder()
                .username(username)
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .phone(testUtils.generateRandomPhoneNumber())
                .address(createAddress())
                .dateOfBirth("1990-01-01")
                .isActive(true)
                .roles(Arrays.asList("USER"))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        logger.debug("Created invalid user data: {}", description);
        return user;
    }

    private User createUpdateUser(String firstName, String lastName, String email) {
        return User.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private User.Address createAddress() {
        return User.Address.builder()
                .street(testUtils.generateRandomString("street") + " Avenue")
                .city("Test City")
                .state("Test State")
                .zipCode(String.valueOf(testUtils.generateRandomInt(10000, 99999)))
                .country("US")
                .build();
    }

    /**
     * Parameterized data providers for specific test scenarios
     */
    @DataProvider(name = "userRoles", parallel = true)
    public Object[][] getUserRoleData() {
        return new Object[][]{
            {"ADMIN", true},
            {"USER", true},
            {"CUSTOMER", true},
            {"MANAGER", true},
            {"GUEST", false},
            {"INVALID_ROLE", false}
        };
    }

    @DataProvider(name = "userStatuses", parallel = true)
    public Object[][] getUserStatusData() {
        return new Object[][]{
            {true, "Active user"},
            {false, "Inactive user"}
        };
    }

    @DataProvider(name = "phoneNumberFormats", parallel = true)
    public Object[][] getPhoneNumberData() {
        return new Object[][]{
            {"+1234567890", true},
            {"1234567890", true},
            {"+1-234-567-890", false},
            {"123-456-7890", false},
            {"invalid-phone", false},
            {"", false},
            {null, false}
        };
    }

    @DataProvider(name = "emailFormats", parallel = true)
    public Object[][] getEmailData() {
        return new Object[][]{
            {"valid@example.com", true},
            {"user.name@domain.co.uk", true},
            {"user+tag@example.com", true},
            {"invalid-email", false},
            {"@domain.com", false},
            {"user@", false},
            {"", false},
            {null, false}
        };
    }
}
