package com.automation.dataproviders;

import com.automation.dto.Product;
import com.automation.interfaces.TestDataProvider;
import com.automation.utils.TestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.DataProvider;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

/**
 * Data provider for Product-related test data
 */
public class ProductDataProvider implements TestDataProvider {
    private static final Logger logger = LoggerFactory.getLogger(ProductDataProvider.class);
    private final TestUtils testUtils;

    public ProductDataProvider() {
        this.testUtils = new TestUtils();
    }

    @Override
    public Object[][] getUserTestData() {
        // Delegate to UserDataProvider if needed
        return new Object[0][0];
    }

    @Override
    @DataProvider(name = "validProductData", parallel = true)
    public Object[][] getProductTestData() {
        logger.info("Generating product test data");
        
        return new Object[][]{
            {createValidProduct("Laptop", "High-performance laptop", new BigDecimal("999.99"), "Electronics")},
            {createValidProduct("Smartphone", "Latest smartphone model", new BigDecimal("699.99"), "Electronics")},
            {createValidProduct("Book", "Programming guide", new BigDecimal("49.99"), "Books")},
            {createValidProduct("Headphones", "Wireless headphones", new BigDecimal("199.99"), "Electronics")},
            {createValidProduct("Coffee Maker", "Automatic coffee maker", new BigDecimal("129.99"), "Appliances")}
        };
    }

    @Override
    public Object[][] getOrderTestData() {
        // Delegate to OrderDataProvider if needed
        return new Object[0][0];
    }

    @DataProvider(name = "invalidProductData", parallel = true)
    public Object[][] getInvalidProductData() {
        logger.info("Generating invalid product test data");
        
        return new Object[][]{
            // Invalid prices
            {createInvalidProduct("Product1", "Description", new BigDecimal("-10.00"), "Category", "Negative price")},
            {createInvalidProduct("Product2", "Description", BigDecimal.ZERO, "Category", "Zero price")},
            {createInvalidProduct("Product3", "Description", new BigDecimal("999999.99"), "Category", "Extremely high price")},
            
            // Empty/null fields
            {createInvalidProduct("", "Description", new BigDecimal("10.00"), "Category", "Empty name")},
            {createInvalidProduct("Product4", "", new BigDecimal("10.00"), "Category", "Empty description")},
            {createInvalidProduct("Product5", "Description", new BigDecimal("10.00"), "", "Empty category")},
            
            // Invalid stock quantities
            {createInvalidProductWithStock("Product6", "Description", new BigDecimal("10.00"), "Category", -5, "Negative stock")},
            {createInvalidProductWithStock("Product7", "Description", new BigDecimal("10.00"), "Category", 0, "Zero stock but available")}
        };
    }

    @DataProvider(name = "productSearchData", parallel = true)
    public Object[][] getProductSearchData() {
        return new Object[][]{
            {"Electronics", "category"},
            {"Laptop", "name"},
            {"Programming", "description"},
            {"999.99", "price"},
            {"Available", "status"}
        };
    }

    @DataProvider(name = "productFilterData", parallel = true)
    public Object[][] getProductFilterData() {
        return new Object[][]{
            {new BigDecimal("0.00"), new BigDecimal("100.00"), "Low price range"},
            {new BigDecimal("100.00"), new BigDecimal("500.00"), "Medium price range"},
            {new BigDecimal("500.00"), new BigDecimal("1000.00"), "High price range"},
            {new BigDecimal("1000.00"), new BigDecimal("9999.99"), "Premium price range"}
        };
    }

    @DataProvider(name = "productCategories", parallel = true)
    public Object[][] getProductCategories() {
        return new Object[][]{
            {"Electronics", true},
            {"Books", true},
            {"Clothing", true},
            {"Home & Garden", true},
            {"Sports", true},
            {"InvalidCategory", false}
        };
    }

    @Override
    public Object[][] getInvalidTestData() {
        return getInvalidProductData();
    }

    @Override
    public Object[][] getTestDataFromFile(String fileName) {
        logger.info("Loading product test data from file: {}", fileName);
        // Implementation for reading from files
        return new Object[0][0];
    }

    @Override
    public Object[][] getTestDataFromDatabase(String query) {
        logger.info("Loading product test data from database query: {}", query);
        // Implementation for reading from database
        return new Object[0][0];
    }

    /**
     * Helper methods for creating test data
     */
    private Product createValidProduct(String name, String description, BigDecimal price, String categoryName) {
        return Product.builder()
                .name(name)
                .description(description)
                .price(price)
                .currency("USD")
                .category(createCategory(categoryName))
                .brand(testUtils.generateRandomString("Brand"))
                .sku(testUtils.generateRandomString("SKU"))
                .stockQuantity(testUtils.generateRandomInt(1, 100))
                .isAvailable(true)
                .tags(Arrays.asList("tag1", "tag2", "popular"))
                .images(Arrays.asList("image1.jpg", "image2.jpg"))
                .specifications(Arrays.asList(
                    createSpecification("Weight", "2.5", "kg"),
                    createSpecification("Color", "Black", null)
                ))
                .rating(createRating())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private Product createInvalidProduct(String name, String description, BigDecimal price, String categoryName, String errorDescription) {
        Product product = Product.builder()
                .name(name)
                .description(description)
                .price(price)
                .currency("USD")
                .category(createCategory(categoryName))
                .brand(testUtils.generateRandomString("Brand"))
                .sku(testUtils.generateRandomString("SKU"))
                .stockQuantity(testUtils.generateRandomInt(1, 100))
                .isAvailable(true)
                .tags(Arrays.asList("tag1", "tag2"))
                .images(Arrays.asList("image1.jpg"))
                .specifications(Collections.emptyList())
                .rating(createRating())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        logger.debug("Created invalid product data: {}", errorDescription);
        return product;
    }

    private Product createInvalidProductWithStock(String name, String description, BigDecimal price, String categoryName, int stock, String errorDescription) {
        Product product = createInvalidProduct(name, description, price, categoryName, errorDescription);
        product.setStockQuantity(stock);
        product.setIsAvailable(stock > 0);
        return product;
    }

    private Product.Category createCategory(String name) {
        return Product.Category.builder()
                .id((long) testUtils.generateRandomInt(1, 100))
                .name(name)
                .parentId(null)
                .build();
    }

    private Product.Specification createSpecification(String name, String value, String unit) {
        return Product.Specification.builder()
                .name(name)
                .value(value)
                .unit(unit)
                .build();
    }

    private Product.Rating createRating() {
        return Product.Rating.builder()
                .average(new BigDecimal(String.valueOf(testUtils.generateRandomInt(1, 5) + Math.random())))
                .count(testUtils.generateRandomInt(10, 1000))
                .distribution(Arrays.asList(
                    createRatingDistribution(5, testUtils.generateRandomInt(50, 200)),
                    createRatingDistribution(4, testUtils.generateRandomInt(30, 150)),
                    createRatingDistribution(3, testUtils.generateRandomInt(20, 100)),
                    createRatingDistribution(2, testUtils.generateRandomInt(10, 50)),
                    createRatingDistribution(1, testUtils.generateRandomInt(5, 25))
                ))
                .build();
    }

    private Product.RatingDistribution createRatingDistribution(int stars, int count) {
        return Product.RatingDistribution.builder()
                .stars(stars)
                .count(count)
                .build();
    }
}
