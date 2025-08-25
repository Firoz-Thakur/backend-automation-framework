package com.automation.enums;

import lombok.Getter;

/**
 * Enum representing different environments for testing
 */
@Getter
public enum Environment {
    DEV("https://api-dev.example.com", "dev-db-host", 5432, "dev_db", "dev_user", "dev_password"),
    QA("https://api-qa.example.com", "qa-db-host", 5432, "qa_db", "qa_user", "qa_password"),
    UAT("https://api-uat.example.com", "uat-db-host", 5432, "uat_db", "uat_user", "uat_password"),
    PROD("https://api.example.com", "prod-db-host", 5432, "prod_db", "prod_user", "prod_password");

    private final String baseUrl;
    private final String dbHost;
    private final int dbPort;
    private final String dbName;
    private final String dbUser;
    private final String dbPassword;

    Environment(String baseUrl, String dbHost, int dbPort, String dbName, String dbUser, String dbPassword) {
        this.baseUrl = baseUrl;
        this.dbHost = dbHost;
        this.dbPort = dbPort;
        this.dbName = dbName;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
    }

    public String getDbUrl() {
        return String.format("jdbc:postgresql://%s:%d/%s", dbHost, dbPort, dbName);
    }

    public static Environment fromString(String env) {
        if (env == null) {
            return DEV;
        }
        try {
            return Environment.valueOf(env.toUpperCase());
        } catch (IllegalArgumentException e) {
            return DEV;
        }
    }
}
