package com.automation.integration;

import com.automation.base.BaseTest;
import com.automation.config.ConfigManager;
import com.automation.dataproviders.ProductDataProvider;
import com.automation.dto.Product;
import com.automation.enums.HttpStatusCode;

import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Integration tests for Product API endpoints
 */
/**
 * Product API tests using FakeStore API
 * Pretty good API for e-commerce testing
 */
public class ProductApiTests extends BaseTest {

    private String authToken;
    private Long createdProductId;
    private ConfigManager configManager = ConfigManager.getInstance();

    @Override
    protected void setupTestClass() {
        logger.info("Setting up ProductApiTests class");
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
        logger.info("Cleaning up ProductApiTests class");
        if (createdProductId != null) {
            deleteTestProduct(createdProductId);
        }
    }

    @Test(priority = 1, groups = {"smoke", "product"})
    // product creation test
    public void testCreateProduct() {
        logTestStep("Testing product creation with valid data");
        
        Map<String, Object> productRequest = new HashMap<>();
        productRequest.put("title", "Test Product");
        productRequest.put("price", 13.5);
        productRequest.put("description", "lorem ipsum set");
        productRequest.put("image", "https://i.pravatar.cc");
        productRequest.put("category", "electronic");
        
        String productsUrl = configManager.getProductsApiUrl();
        Response response = apiClient.post(productsUrl + "/products", productRequest, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK); // Fake Store API returns 200 instead of 201
        responseValidator.validateResponseContains(response, "title", "Test Product");
        responseValidator.validateResponseContains(response, "price", 13.5);
        responseValidator.validateFieldNotNull(response, "id");
        
        createdProductId = response.jsonPath().getLong("id");
        
        logger.info("Product creation test completed successfully for product: {}", productRequest.get("title"));
    }

    @Test(priority = 2, groups = {"smoke", "product"})
    // get single product test
    public void testGetProductById() {
        logTestStep("Testing product retrieval by ID");
        
        // Using a known product ID from Fake Store API
        Long productId = 1L;
        String productsUrl = configManager.getProductsApiUrl();
        Response response = apiClient.get(productsUrl + "/products/" + productId, null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "id", productId);
        responseValidator.validateFieldNotNull(response, "title");
        responseValidator.validateFieldNotNull(response, "price");
        responseValidator.validateFieldNotNull(response, "category");
        responseValidator.validateResponseTime(response, 2000);
        
        logger.info("Product retrieval test completed for ID: {}", productId);
    }

    @Test(priority = 3, groups = {"regression", "product"})
    // get all products - should return 20 items
    public void testGetAllProducts() {
        logTestStep("Testing product list retrieval");
        
        String productsUrl = configManager.getProductsApiUrl();
        Response response = apiClient.get(productsUrl + "/products", null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        
        // Validate response is array of products
        List<Map<String, Object>> products = response.jsonPath().getList("$");
        softAssertTrue(products.size() > 0, "Should have products in response");
        
        // Validate first product structure
        if (!products.isEmpty()) {
            responseValidator.validateFieldNotNull(response, "[0].id");
            responseValidator.validateFieldNotNull(response, "[0].title");
            responseValidator.validateFieldNotNull(response, "[0].price");
            responseValidator.validateFieldNotNull(response, "[0].category");
        }
        
        assertAllSoftAssertions();
        logger.info("Product list retrieval test completed with {} products", products.size());
    }

    @Test(priority = 4, groups = {"regression", "product"})
    // category filtering test
    public void testGetProductsByCategory() {
        logTestStep("Testing product filtering by category");
        
        String category = "electronics";
        String productsUrl = configManager.getProductsApiUrl();
        Response response = apiClient.get(productsUrl + "/products/category/" + category, null, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        
        // Validate response is array of products
        List<Map<String, Object>> products = response.jsonPath().getList("$");
        softAssertTrue(products.size() > 0, "Should have electronics products in response");
        
        // Validate all products are in the electronics category
        for (int i = 0; i < products.size(); i++) {
            responseValidator.validateResponseContains(response, "[" + i + "].category", category);
        }
        
        assertAllSoftAssertions();
        logger.info("Product category filtering test completed for: {}", category);
    }

    @Test(priority = 5, groups = {"regression", "product"})
    // update product test
    public void testUpdateProduct() {
        logTestStep("Testing product update");
        
        // Using a known product ID from Fake Store API
        Long productId = 7L;
        
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("title", "Updated Product Name");
        updateData.put("price", 199.99);
        updateData.put("description", "Updated description");
        updateData.put("image", "https://i.pravatar.cc");
        updateData.put("category", "electronic");
        
        String productsUrl = configManager.getProductsApiUrl();
        Response response = apiClient.put(productsUrl + "/products/" + productId, updateData, null);
        
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        responseValidator.validateResponseContains(response, "title", "Updated Product Name");
        responseValidator.validateResponseContains(response, "price", 199.99);
        responseValidator.validateFieldNotNull(response, "id");
        
        logger.info("Product update test completed for ID: {}", productId);
    }

    @Test(priority = 6, groups = {"regression", "product"})
    // 404 scenario test
    public void testGetNonExistentProduct() {
        logTestStep("Testing retrieval of non-existent product");
        
        Long nonExistentProductId = 999999L;
        String productsUrl = configManager.getProductsApiUrl();
        Response response = apiClient.get(productsUrl + "/products/" + nonExistentProductId, null, null);
        
        // Fake Store API returns null for non-existent products
        responseValidator.validateStatusCode(response, HttpStatusCode.OK);
        String responseBody = response.getBody().asString();
        softAssertEquals(responseBody.trim(), "null", "Non-existent product should return null");
        
        assertAllSoftAssertions();
        logger.info("Non-existent product test completed");
    }

    private void authenticateUser() {
        // Fake Store API doesn't require authentication for most operations
        // But we can still test with a mock token for consistency
        authToken = "fake-store-mock-token";
        logger.info("Mock authentication for Fake Store API");
    }

    private void deleteTestProduct(Long productId) {
        try {
            Response response = apiClient.deleteWithAuth("/products/" + productId, authToken);
            if (response.getStatusCode() == 204 || response.getStatusCode() == 200) {
                logger.info("Test product {} deleted successfully", productId);
            } else {
                logger.warn("Failed to delete test product {}, status: {}", productId, response.getStatusCode());
            }
        } catch (Exception e) {
            logger.warn("Error deleting test product {}: {}", productId, e.getMessage());
        }
    }
}
