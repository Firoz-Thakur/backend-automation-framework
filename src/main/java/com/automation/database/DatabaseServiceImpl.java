package com.automation.database;

import com.automation.config.ConfigManager;
import com.automation.interfaces.DatabaseService;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * PostgreSQL implementation of DatabaseService interface
 */
public class DatabaseServiceImpl implements DatabaseService {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseServiceImpl.class);
    
    private final ConfigManager configManager;
    private final DataSource dataSource;
    private Connection connection;
    private boolean isTransactionActive;

    public DatabaseServiceImpl() {
        this.configManager = ConfigManager.getInstance();
        this.dataSource = createDataSource();
        this.isTransactionActive = false;
        logger.info("DatabaseService initialized");
    }

    private DataSource createDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(configManager.getDbUrl());
        config.setUsername(configManager.getDbUser());
        config.setPassword(configManager.getDbPassword());
        config.setDriverClassName("org.postgresql.Driver");
        
        // Connection pool settings
        config.setMaximumPoolSize(configManager.getDbMaxPoolSize());
        config.setMinimumIdle(2);
        config.setConnectionTimeout(configManager.getDbConnectionTimeout());
        config.setIdleTimeout(600000); // 10 minutes
        config.setMaxLifetime(1800000); // 30 minutes
        config.setLeakDetectionThreshold(60000); // 1 minute
        
        // Additional settings
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        
        logger.info("Database connection pool configured for: {}", configManager.getDbUrl());
        return new HikariDataSource(config);
    }

    private Connection getConnection() throws SQLException {
        if (isTransactionActive && connection != null && !connection.isClosed()) {
            return connection;
        }
        return dataSource.getConnection();
    }

    @Override
    public List<Map<String, Object>> executeQuery(String query, Object... parameters) {
        logger.debug("Executing query: {} with parameters: {}", query, Arrays.toString(parameters));
        
        List<Map<String, Object>> results = new ArrayList<>();
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = prepareStatement(conn, query, parameters);
             ResultSet rs = stmt.executeQuery()) {
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                results.add(row);
            }
            
            logger.debug("Query returned {} rows", results.size());
            
        } catch (SQLException e) {
            logger.error("Error executing query: {}", e.getMessage());
            throw new RuntimeException("Database query failed", e);
        }
        
        return results;
    }

    @Override
    public int executeUpdate(String query, Object... parameters) {
        logger.debug("Executing update: {} with parameters: {}", query, Arrays.toString(parameters));
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = prepareStatement(conn, query, parameters)) {
            
            int affectedRows = stmt.executeUpdate();
            logger.debug("Update affected {} rows", affectedRows);
            return affectedRows;
            
        } catch (SQLException e) {
            logger.error("Error executing update: {}", e.getMessage());
            throw new RuntimeException("Database update failed", e);
        }
    }

    @Override
    public Map<String, Object> executeQuerySingle(String query, Object... parameters) {
        List<Map<String, Object>> results = executeQuery(query, parameters);
        
        if (results.isEmpty()) {
            return null;
        }
        
        if (results.size() > 1) {
            logger.warn("Query returned {} rows, expected single row", results.size());
        }
        
        return results.get(0);
    }

    @Override
    public boolean verifyDataExists(String tableName, Map<String, Object> conditions) {
        StringBuilder query = new StringBuilder("SELECT COUNT(*) as count FROM ");
        query.append(tableName);
        
        if (conditions != null && !conditions.isEmpty()) {
            query.append(" WHERE ");
            List<String> conditionList = new ArrayList<>();
            for (String column : conditions.keySet()) {
                conditionList.add(column + " = ?");
            }
            query.append(String.join(" AND ", conditionList));
        }
        
        Object[] parameters = conditions != null ? conditions.values().toArray() : new Object[0];
        Map<String, Object> result = executeQuerySingle(query.toString(), parameters);
        
        if (result != null) {
            Number count = (Number) result.get("count");
            return count != null && count.intValue() > 0;
        }
        
        return false;
    }

    @Override
    public int getRecordCount(String tableName, Map<String, Object> conditions) {
        StringBuilder query = new StringBuilder("SELECT COUNT(*) as count FROM ");
        query.append(tableName);
        
        if (conditions != null && !conditions.isEmpty()) {
            query.append(" WHERE ");
            List<String> conditionList = new ArrayList<>();
            for (String column : conditions.keySet()) {
                conditionList.add(column + " = ?");
            }
            query.append(String.join(" AND ", conditionList));
        }
        
        Object[] parameters = conditions != null ? conditions.values().toArray() : new Object[0];
        Map<String, Object> result = executeQuerySingle(query.toString(), parameters);
        
        if (result != null) {
            Number count = (Number) result.get("count");
            return count != null ? count.intValue() : 0;
        }
        
        return 0;
    }

    @Override
    public void beginTransaction() {
        try {
            if (isTransactionActive) {
                logger.warn("Transaction already active, committing current transaction");
                commitTransaction();
            }
            
            connection = dataSource.getConnection();
            connection.setAutoCommit(false);
            isTransactionActive = true;
            logger.debug("Transaction started");
            
        } catch (SQLException e) {
            logger.error("Error beginning transaction: {}", e.getMessage());
            throw new RuntimeException("Failed to begin transaction", e);
        }
    }

    @Override
    public void commitTransaction() {
        if (!isTransactionActive) {
            logger.warn("No active transaction to commit");
            return;
        }
        
        try {
            connection.commit();
            connection.setAutoCommit(true);
            connection.close();
            connection = null;
            isTransactionActive = false;
            logger.debug("Transaction committed");
            
        } catch (SQLException e) {
            logger.error("Error committing transaction: {}", e.getMessage());
            rollbackTransaction();
            throw new RuntimeException("Failed to commit transaction", e);
        }
    }

    @Override
    public void rollbackTransaction() {
        if (!isTransactionActive) {
            logger.warn("No active transaction to rollback");
            return;
        }
        
        try {
            connection.rollback();
            connection.setAutoCommit(true);
            connection.close();
            connection = null;
            isTransactionActive = false;
            logger.debug("Transaction rolled back");
            
        } catch (SQLException e) {
            logger.error("Error rolling back transaction: {}", e.getMessage());
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException closeException) {
                logger.error("Error closing connection after rollback failure: {}", closeException.getMessage());
            }
            connection = null;
            isTransactionActive = false;
        }
    }

    @Override
    public void closeConnection() {
        if (isTransactionActive) {
            rollbackTransaction();
        }
        
        if (dataSource instanceof HikariDataSource) {
            ((HikariDataSource) dataSource).close();
            logger.info("Database connection pool closed");
        }
    }

    private PreparedStatement prepareStatement(Connection conn, String query, Object... parameters) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(query);
        
        if (parameters != null) {
            for (int i = 0; i < parameters.length; i++) {
                stmt.setObject(i + 1, parameters[i]);
            }
        }
        
        return stmt;
    }

    /**
     * Utility methods for common database operations
     */
    public boolean tableExists(String tableName) {
        String query = "SELECT COUNT(*) as count FROM information_schema.tables WHERE table_name = ?";
        Map<String, Object> result = executeQuerySingle(query, tableName.toLowerCase());
        
        if (result != null) {
            Number count = (Number) result.get("count");
            return count != null && count.intValue() > 0;
        }
        
        return false;
    }

    public List<String> getTableColumns(String tableName) {
        String query = "SELECT column_name FROM information_schema.columns WHERE table_name = ? ORDER BY ordinal_position";
        List<Map<String, Object>> results = executeQuery(query, tableName.toLowerCase());
        
        List<String> columns = new ArrayList<>();
        for (Map<String, Object> row : results) {
            columns.add((String) row.get("column_name"));
        }
        
        return columns;
    }

    public Map<String, Object> getLastInsertedRecord(String tableName, String primaryKeyColumn) {
        String query = String.format("SELECT * FROM %s ORDER BY %s DESC LIMIT 1", tableName, primaryKeyColumn);
        return executeQuerySingle(query);
    }

    public void truncateTable(String tableName) {
        String query = "TRUNCATE TABLE " + tableName + " RESTART IDENTITY CASCADE";
        executeUpdate(query);
        logger.info("Table {} truncated", tableName);
    }
}
