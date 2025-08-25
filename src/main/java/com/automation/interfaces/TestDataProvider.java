package com.automation.interfaces;

/**
 * Interface defining the contract for test data providers
 */
public interface TestDataProvider {
    
    /**
     * Get user test data
     */
    Object[][] getUserTestData();
    
    /**
     * Get product test data
     */
    Object[][] getProductTestData();
    
    /**
     * Get order test data
     */
    Object[][] getOrderTestData();
    
    /**
     * Get invalid test data
     */
    Object[][] getInvalidTestData();
    
    /**
     * Get test data from external file
     */
    Object[][] getTestDataFromFile(String fileName);
    
    /**
     * Get test data from database
     */
    Object[][] getTestDataFromDatabase(String query);
}
