package com.automation.integration;

import com.automation.base.BaseTest;
import com.automation.dto.Order;
import com.automation.dto.Product;
import com.automation.dto.User;
import com.automation.enums.HttpStatusCode;
import com.automation.mocks.WireMockManager;

import io.restassured.response.Response;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Integration tests demonstrating API chaining scenarios
 * This class tests complete user workflows that involve multiple API calls
 */
/**
 * End-to-end workflow tests
 * These test multiple APIs working together
 */
public class ApiChainingTests extends BaseTest {

    private String authToken;
    private Long testUserId;
    private Long testProductId;
    private Long testOrderId;
    private WireMockManager wireMockManager;

    @Override
    protected void setupTestClass() {
        logger.info("Setting up ApiChainingTests class");
        
        // Start WireMock for external service mocking
        wireMockManager = WireMockManager.getInstance();
        wireMockManager.startServer(8090);
        setupMockServices();
        
        // Authenticate
        authenticateUser();
    }

    @Override
    protected void setupTestMethod(Method method) {
        logger.info("Setting up test method: {}", method.getName());
    }

    @Override
    protected void cleanupTestMethod(Method method) {
        logger.info("Cleaning up test method: {}", method.getName());
    }

    @Override
    protected void cleanupTestClass() {
        logger.info("Cleaning up ApiChainingTests class");
        
        // Clean up test data in reverse order
        cleanupTestData();
        
        // Stop WireMock server
        if (wireMockManager != null) {
            wireMockManager.stopServer();
        }
    }

    @Test(priority = 1, groups = {"integration", "chaining"})
    // full user registration flow test
    public void testCompleteUserRegistrationWorkflow() {
        logTestStep("Starting complete user registration workflow");
        
        // Step 1: Create a new user
        User newUser = createTestUser();
        Response userResponse = apiClient.post("/users/register", newUser, null);
        
        responseValidator.validateStatusCode(userResponse, HttpStatusCode.CREATED);
        testUserId = userResponse.jsonPath().getLong("id");
        String verificationToken = userResponse.jsonPath().getString("verificationToken");
        
        // Validate user is created but not verified
        responseValidator.validateResponseContains(userResponse, "isVerified", false);
        responseValidator.validateFieldNotNull(userResponse, "verificationToken");
        
        // Step 2: Verify email (simulate email verification)
        Map<String, String> verificationRequest = new HashMap<>();
        verificationRequest.put("token", verificationToken);
        
        Response verificationResponse = apiClient.post("/users/verify-email", verificationRequest, null);
        responseValidator.validateStatusCode(verificationResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(verificationResponse, "isVerified", true);
        
        // Step 3: Login with verified account
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("username", newUser.getUsername());
        loginRequest.put("password", "testPassword123");
        
        Response loginResponse = apiClient.post("/auth/login", loginRequest, null);
        responseValidator.validateStatusCode(loginResponse, HttpStatusCode.OK);
        String userToken = loginResponse.jsonPath().getString("token");
        
        // Step 4: Update user profile
        User profileUpdate = User.builder()
                .firstName("Updated")
                .lastName("Profile")
                .phone("+1234567890")
                .build();
        
        Response profileResponse = apiClient.putWithAuth("/users/" + testUserId + "/profile", 
                                                        profileUpdate, userToken);
        responseValidator.validateStatusCode(profileResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(profileResponse, "firstName", "Updated");
        
        // Validate complete workflow with database
        String dbQuery = "SELECT username, email, is_verified, first_name FROM users WHERE id = ?";
        Map<String, Object> dbResult = databaseService.executeQuerySingle(dbQuery, testUserId);
        
        softAssertEquals(dbResult.get("username"), newUser.getUsername(), "Username should match in DB");
        softAssertEquals(dbResult.get("email"), newUser.getEmail(), "Email should match in DB");
        softAssertEquals(dbResult.get("is_verified"), true, "User should be verified in DB");
        softAssertEquals(dbResult.get("first_name"), "Updated", "First name should be updated in DB");
        
        assertAllSoftAssertions();
        logger.info("Complete user registration workflow test completed successfully");
    }

    @Test(priority = 2, groups = {"integration", "chaining"}, dependsOnMethods = "testCompleteUserRegistrationWorkflow")
    // product management workflow
    public void testProductManagementWorkflow() {
        logTestStep("Starting product management workflow");
        
        // Step 1: Create a new product
        Product newProduct = createTestProduct();
        Response productResponse = apiClient.postWithAuth("/products", newProduct, authToken);
        
        responseValidator.validateStatusCode(productResponse, HttpStatusCode.CREATED);
        testProductId = productResponse.jsonPath().getLong("id");
        responseValidator.validateResponseContains(productResponse, "name", newProduct.getName());
        responseValidator.validateResponseContains(productResponse, "price", newProduct.getPrice());
        
        // Step 2: Update product inventory
        Map<String, Object> inventoryUpdate = new HashMap<>();
        inventoryUpdate.put("stockQuantity", 100);
        inventoryUpdate.put("isAvailable", true);
        
        Response inventoryResponse = apiClient.patchWithAuth("/products/" + testProductId + "/inventory", 
                                                           inventoryUpdate, authToken);
        responseValidator.validateStatusCode(inventoryResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(inventoryResponse, "stockQuantity", 100);
        
        // Step 3: Add product images
        Map<String, Object> imageRequest = new HashMap<>();
        imageRequest.put("images", Arrays.asList("image1.jpg", "image2.jpg", "image3.jpg"));
        
        Response imageResponse = apiClient.postWithAuth("/products/" + testProductId + "/images", 
                                                       imageRequest, authToken);
        responseValidator.validateStatusCode(imageResponse, HttpStatusCode.OK);
        responseValidator.validateArrayElements(imageResponse, "images", 3);
        
        // Step 4: Verify product is available in search
        Map<String, Object> searchParams = new HashMap<>();
        searchParams.put("query", newProduct.getName());
        
        Response searchResponse = apiClient.get("/products/search", null, searchParams);
        responseValidator.validateStatusCode(searchResponse, HttpStatusCode.OK);
        
        // Validate the product appears in search results
        boolean productFound = searchResponse.jsonPath().getList("data")
                .stream()
                .anyMatch(item -> {
                    Map<String, Object> product = (Map<String, Object>) item;
                    return testProductId.equals(((Number) product.get("id")).longValue());
                });
        
        softAssertTrue(productFound, "Product should be found in search results");
        assertAllSoftAssertions();
        logger.info("Product management workflow test completed successfully");
    }

    @Test(priority = 3, groups = {"integration", "chaining"}, 
          dependsOnMethods = {"testCompleteUserRegistrationWorkflow", "testProductManagementWorkflow"})
    // end-to-end purchase flow - complex test
    public void testCompletePurchaseWorkflow() {
        logTestStep("Starting complete purchase workflow");
        
        // Get user token for the created user
        String userToken = getUserToken();
        
        // Step 1: Add product to cart
        Map<String, Object> cartItem = new HashMap<>();
        cartItem.put("productId", testProductId);
        cartItem.put("quantity", 2);
        
        Response cartResponse = apiClient.postWithAuth("/cart/items", cartItem, userToken);
        responseValidator.validateStatusCode(cartResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(cartResponse, "productId", testProductId);
        responseValidator.validateResponseContains(cartResponse, "quantity", 2);
        
        // Step 2: Get cart total
        Response cartTotalResponse = apiClient.getWithAuth("/cart/total", userToken, null);
        responseValidator.validateStatusCode(cartTotalResponse, HttpStatusCode.OK);
        responseValidator.validateFieldNotNull(cartTotalResponse, "subtotal");
        responseValidator.validateFieldNotNull(cartTotalResponse, "tax");
        responseValidator.validateFieldNotNull(cartTotalResponse, "total");
        
        BigDecimal cartTotal = new BigDecimal(cartTotalResponse.jsonPath().getString("total"));
        
        // Step 3: Create order from cart
        Map<String, Object> orderRequest = new HashMap<>();
        orderRequest.put("shippingAddress", createShippingAddress());
        orderRequest.put("paymentMethod", "CREDIT_CARD");
        orderRequest.put("paymentToken", "mock_payment_token_123");
        
        Response orderResponse = apiClient.postWithAuth("/orders", orderRequest, userToken);
        responseValidator.validateStatusCode(orderResponse, HttpStatusCode.CREATED);
        testOrderId = orderResponse.jsonPath().getLong("id");
        responseValidator.validateResponseContains(orderResponse, "status", "PENDING");
        responseValidator.validateFieldNotNull(orderResponse, "orderNumber");
        
        // Step 4: Process payment (mock external payment service)
        mockPaymentProcessing(orderResponse.jsonPath().getString("orderNumber"), cartTotal);
        
        Map<String, String> paymentRequest = new HashMap<>();
        paymentRequest.put("paymentToken", "mock_payment_token_123");
        paymentRequest.put("amount", cartTotal.toString());
        
        Response paymentResponse = apiClient.postWithAuth("/orders/" + testOrderId + "/payment", 
                                                         paymentRequest, userToken);
        responseValidator.validateStatusCode(paymentResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(paymentResponse, "paymentStatus", "COMPLETED");
        
        // Step 5: Verify order status update
        waitForSeconds(2); // Allow time for async processing
        
        Response orderStatusResponse = apiClient.getWithAuth("/orders/" + testOrderId, userToken, null);
        responseValidator.validateStatusCode(orderStatusResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(orderStatusResponse, "status", "CONFIRMED");
        
        // Step 6: Verify inventory reduction
        Response productInventoryResponse = apiClient.get("/products/" + testProductId, null, null);
        responseValidator.validateStatusCode(productInventoryResponse, HttpStatusCode.OK);
        
        int updatedStock = productInventoryResponse.jsonPath().getInt("stockQuantity");
        softAssertEquals(updatedStock, 98, "Stock should be reduced by 2 (100 - 2 = 98)");
        
        // Validate complete workflow with database
        validatePurchaseWorkflowInDatabase();
        
        assertAllSoftAssertions();
        logger.info("Complete purchase workflow test completed successfully");
    }

    @Test(priority = 4, groups = {"integration", "chaining"})
    // order tracking workflow
    public void testOrderTrackingWorkflow() {
        logTestStep("Starting order tracking workflow");
        
        if (testOrderId == null) {
            throw new RuntimeException("No order available for tracking test");
        }
        
        String userToken = getUserToken();
        
        // Step 1: Update order to processing
        Map<String, String> statusUpdate = new HashMap<>();
        statusUpdate.put("status", "PROCESSING");
        statusUpdate.put("notes", "Order is being prepared");
        
        Response processingResponse = apiClient.patchWithAuth("/orders/" + testOrderId + "/status", 
                                                             statusUpdate, authToken);
        responseValidator.validateStatusCode(processingResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(processingResponse, "status", "PROCESSING");
        
        // Step 2: Add shipping information
        Map<String, Object> shippingInfo = new HashMap<>();
        shippingInfo.put("carrier", "UPS");
        shippingInfo.put("trackingNumber", "1Z123456789");
        shippingInfo.put("estimatedDelivery", "2024-12-31");
        
        Response shippingResponse = apiClient.postWithAuth("/orders/" + testOrderId + "/shipping", 
                                                          shippingInfo, authToken);
        responseValidator.validateStatusCode(shippingResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(shippingResponse, "trackingNumber", "1Z123456789");
        
        // Step 3: Update order to shipped
        statusUpdate.put("status", "SHIPPED");
        statusUpdate.put("notes", "Order has been shipped");
        
        Response shippedResponse = apiClient.patchWithAuth("/orders/" + testOrderId + "/status", 
                                                          statusUpdate, authToken);
        responseValidator.validateStatusCode(shippedResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(shippedResponse, "status", "SHIPPED");
        
        // Step 4: Get order tracking information
        Response trackingResponse = apiClient.getWithAuth("/orders/" + testOrderId + "/tracking", 
                                                         userToken, null);
        responseValidator.validateStatusCode(trackingResponse, HttpStatusCode.OK);
        responseValidator.validateResponseContains(trackingResponse, "trackingNumber", "1Z123456789");
        responseValidator.validateResponseContains(trackingResponse, "carrier", "UPS");
        responseValidator.validateResponseContains(trackingResponse, "status", "SHIPPED");
        
        logger.info("Order tracking workflow test completed successfully");
    }

    /**
     * Helper methods
     */
    private void authenticateUser() {
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("username", "admin");
        loginRequest.put("password", "password123");

        Response response = apiClient.post("/auth/login", loginRequest, null);
        if (response.getStatusCode() == 200) {
            authToken = response.jsonPath().getString("token");
        } else {
            authToken = "mock-admin-token";
        }
    }

    private String getUserToken() {
        if (testUserId == null) {
            return "mock-user-token";
        }
        
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("userId", testUserId.toString());
        
        Response response = apiClient.post("/auth/user-token", loginRequest, null);
        if (response.getStatusCode() == 200) {
            return response.jsonPath().getString("token");
        }
        return "mock-user-token";
    }

    private User createTestUser() {
        return User.builder()
                .username(testUtils.generateRandomString("user"))
                .email(testUtils.generateRandomEmail())
                .firstName("Test")
                .lastName("User")
                .phone(testUtils.generateRandomPhoneNumber())
                .isActive(true)
                .build();
    }

    private Product createTestProduct() {
        return Product.builder()
                .name(testUtils.generateRandomString("Product"))
                .description("Test product for automation")
                .price(new BigDecimal("99.99"))
                .currency("USD")
                .brand("Test Brand")
                .sku(testUtils.generateRandomString("SKU"))
                .stockQuantity(100)
                .isAvailable(true)
                .build();
    }

    private Map<String, Object> createShippingAddress() {
        Map<String, Object> address = new HashMap<>();
        address.put("street", "123 Test Street");
        address.put("city", "Test City");
        address.put("state", "Test State");
        address.put("zipCode", "12345");
        address.put("country", "US");
        return address;
    }

    private void setupMockServices() {
        // Mock external payment service
        String paymentResponse = "{\"status\":\"SUCCESS\",\"transactionId\":\"txn_123456\",\"amount\":199.98}";
        wireMockManager.mockPostEndpoint("/payment/process", HttpStatusCode.OK, paymentResponse);
        
        // Mock shipping service
        String shippingResponse = "{\"trackingNumber\":\"1Z123456789\",\"estimatedDelivery\":\"2024-12-31\"}";
        wireMockManager.mockPostEndpoint("/shipping/create", HttpStatusCode.OK, shippingResponse);
        
        // Mock notification service
        String notificationResponse = "{\"messageId\":\"msg_789\",\"status\":\"SENT\"}";
        wireMockManager.mockPostEndpoint("/notifications/send", HttpStatusCode.OK, notificationResponse);
    }

    private void mockPaymentProcessing(String orderNumber, BigDecimal amount) {
        String paymentResponse = String.format(
            "{\"status\":\"SUCCESS\",\"transactionId\":\"txn_%s\",\"amount\":%s,\"orderNumber\":\"%s\"}",
            testUtils.generateRandomString(""), amount.toString(), orderNumber
        );
        wireMockManager.mockPostEndpoint("/payment/process/" + orderNumber, HttpStatusCode.OK, paymentResponse);
    }

    private void validatePurchaseWorkflowInDatabase() {
        // Validate order exists in database
        String orderQuery = "SELECT status, total, user_id FROM orders WHERE id = ?";
        Map<String, Object> orderResult = databaseService.executeQuerySingle(orderQuery, testOrderId);
        
        softAssertNotNull(orderResult, "Order should exist in database");
        softAssertEquals(orderResult.get("status"), "CONFIRMED", "Order status should be CONFIRMED in DB");
        softAssertEquals(orderResult.get("user_id"), testUserId, "Order should belong to correct user in DB");
        
        // Validate order items exist
        String itemsQuery = "SELECT COUNT(*) as count FROM order_items WHERE order_id = ?";
        Map<String, Object> itemsResult = databaseService.executeQuerySingle(itemsQuery, testOrderId);
        
        int itemCount = ((Number) itemsResult.get("count")).intValue();
        softAssertTrue(itemCount > 0, "Order should have items in database");
    }

    private void cleanupTestData() {
        try {
            if (testOrderId != null) {
                apiClient.deleteWithAuth("/orders/" + testOrderId, authToken);
            }
            if (testProductId != null) {
                apiClient.deleteWithAuth("/products/" + testProductId, authToken);
            }
            if (testUserId != null) {
                apiClient.deleteWithAuth("/users/" + testUserId, authToken);
            }
        } catch (Exception e) {
            logger.warn("Error during cleanup: {}", e.getMessage());
        }
    }
}
