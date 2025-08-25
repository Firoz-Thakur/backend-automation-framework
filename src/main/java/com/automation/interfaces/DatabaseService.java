package com.automation.interfaces;

import java.sql.ResultSet;
import java.util.List;
import java.util.Map;

/**
 * Interface defining the contract for database operations
 */
public interface DatabaseService {
    
    /**
     * Execute a SELECT query and return results
     */
    List<Map<String, Object>> executeQuery(String query, Object... parameters);
    
    /**
     * Execute an UPDATE/INSERT/DELETE query
     */
    int executeUpdate(String query, Object... parameters);
    
    /**
     * Execute a query and return single result
     */
    Map<String, Object> executeQuerySingle(String query, Object... parameters);
    
    /**
     * Verify data exists in database
     */
    boolean verifyDataExists(String tableName, Map<String, Object> conditions);
    
    /**
     * Get count of records matching conditions
     */
    int getRecordCount(String tableName, Map<String, Object> conditions);
    
    /**
     * Close database connection
     */
    void closeConnection();
    
    /**
     * Begin transaction
     */
    void beginTransaction();
    
    /**
     * Commit transaction
     */
    void commitTransaction();
    
    /**
     * Rollback transaction
     */
    void rollbackTransaction();
}
