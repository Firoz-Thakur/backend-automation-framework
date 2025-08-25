package com.automation.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;

/**
 * Utility class for file operations
 */
public class FileUtils {
    private static final Logger logger = LoggerFactory.getLogger(FileUtils.class);

    /**
     * Read file content as string
     */
    public static String readFileAsString(String filePath) {
        try {
            Path path = Paths.get(filePath);
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Error reading file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to read file", e);
        }
    }

    /**
     * Read file content from classpath as string
     */
    public static String readResourceAsString(String resourcePath) {
        try (InputStream inputStream = FileUtils.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("Resource not found: " + resourcePath);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Error reading resource {}: {}", resourcePath, e.getMessage());
            throw new RuntimeException("Failed to read resource", e);
        }
    }

    /**
     * Write content to file
     */
    public static void writeStringToFile(String content, String filePath) {
        try {
            Path path = Paths.get(filePath);
            Files.createDirectories(path.getParent());
            Files.writeString(path, content, StandardCharsets.UTF_8);
            logger.info("Content written to file: {}", filePath);
        } catch (IOException e) {
            logger.error("Error writing to file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to write to file", e);
        }
    }

    /**
     * Read file lines as list
     */
    public static List<String> readFileLines(String filePath) {
        try {
            Path path = Paths.get(filePath);
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Error reading file lines {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to read file lines", e);
        }
    }

    /**
     * Write lines to file
     */
    public static void writeLinesToFile(List<String> lines, String filePath) {
        try {
            Path path = Paths.get(filePath);
            Files.createDirectories(path.getParent());
            Files.write(path, lines, StandardCharsets.UTF_8);
            logger.info("Lines written to file: {}", filePath);
        } catch (IOException e) {
            logger.error("Error writing lines to file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to write lines to file", e);
        }
    }

    /**
     * Check if file exists
     */
    public static boolean fileExists(String filePath) {
        return Files.exists(Paths.get(filePath));
    }

    /**
     * Create directory if not exists
     */
    public static void createDirectoryIfNotExists(String directoryPath) {
        try {
            Path path = Paths.get(directoryPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                logger.info("Directory created: {}", directoryPath);
            }
        } catch (IOException e) {
            logger.error("Error creating directory {}: {}", directoryPath, e.getMessage());
            throw new RuntimeException("Failed to create directory", e);
        }
    }

    /**
     * Delete file if exists
     */
    public static boolean deleteFile(String filePath) {
        try {
            Path path = Paths.get(filePath);
            boolean deleted = Files.deleteIfExists(path);
            if (deleted) {
                logger.info("File deleted: {}", filePath);
            }
            return deleted;
        } catch (IOException e) {
            logger.error("Error deleting file {}: {}", filePath, e.getMessage());
            return false;
        }
    }

    /**
     * Copy file
     */
    public static void copyFile(String sourcePath, String targetPath) {
        try {
            Path source = Paths.get(sourcePath);
            Path target = Paths.get(targetPath);
            Files.createDirectories(target.getParent());
            Files.copy(source, target);
            logger.info("File copied from {} to {}", sourcePath, targetPath);
        } catch (IOException e) {
            logger.error("Error copying file from {} to {}: {}", sourcePath, targetPath, e.getMessage());
            throw new RuntimeException("Failed to copy file", e);
        }
    }

    /**
     * Get file size in bytes
     */
    public static long getFileSize(String filePath) {
        try {
            Path path = Paths.get(filePath);
            return Files.size(path);
        } catch (IOException e) {
            logger.error("Error getting file size {}: {}", filePath, e.getMessage());
            return -1;
        }
    }

    /**
     * Load properties from file
     */
    public static Properties loadProperties(String filePath) {
        Properties properties = new Properties();
        try (InputStream inputStream = new FileInputStream(filePath)) {
            properties.load(inputStream);
            logger.info("Properties loaded from file: {}", filePath);
        } catch (IOException e) {
            logger.error("Error loading properties from file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to load properties", e);
        }
        return properties;
    }

    /**
     * Load properties from classpath resource
     */
    public static Properties loadPropertiesFromResource(String resourcePath) {
        Properties properties = new Properties();
        try (InputStream inputStream = FileUtils.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("Resource not found: " + resourcePath);
            }
            properties.load(inputStream);
            logger.info("Properties loaded from resource: {}", resourcePath);
        } catch (IOException e) {
            logger.error("Error loading properties from resource {}: {}", resourcePath, e.getMessage());
            throw new RuntimeException("Failed to load properties from resource", e);
        }
        return properties;
    }

    /**
     * Save properties to file
     */
    public static void saveProperties(Properties properties, String filePath, String comments) {
        try {
            Path path = Paths.get(filePath);
            Files.createDirectories(path.getParent());
            try (OutputStream outputStream = Files.newOutputStream(path)) {
                properties.store(outputStream, comments);
                logger.info("Properties saved to file: {}", filePath);
            }
        } catch (IOException e) {
            logger.error("Error saving properties to file {}: {}", filePath, e.getMessage());
            throw new RuntimeException("Failed to save properties", e);
        }
    }

    /**
     * Get file extension
     */
    public static String getFileExtension(String filePath) {
        String fileName = Paths.get(filePath).getFileName().toString();
        int lastDotIndex = fileName.lastIndexOf('.');
        return lastDotIndex > 0 ? fileName.substring(lastDotIndex + 1) : "";
    }

    /**
     * Get filename without extension
     */
    public static String getFilenameWithoutExtension(String filePath) {
        String fileName = Paths.get(filePath).getFileName().toString();
        int lastDotIndex = fileName.lastIndexOf('.');
        return lastDotIndex > 0 ? fileName.substring(0, lastDotIndex) : fileName;
    }

    /**
     * List files in directory
     */
    public static List<String> listFiles(String directoryPath) {
        try {
            Path directory = Paths.get(directoryPath);
            return Files.list(directory)
                    .filter(Files::isRegularFile)
                    .map(Path::toString)
                    .toList();
        } catch (IOException e) {
            logger.error("Error listing files in directory {}: {}", directoryPath, e.getMessage());
            throw new RuntimeException("Failed to list files", e);
        }
    }

    /**
     * Create temporary file
     */
    public static String createTempFile(String prefix, String suffix, String content) {
        try {
            Path tempFile = Files.createTempFile(prefix, suffix);
            if (content != null) {
                Files.writeString(tempFile, content, StandardCharsets.UTF_8);
            }
            logger.info("Temporary file created: {}", tempFile.toString());
            return tempFile.toString();
        } catch (IOException e) {
            logger.error("Error creating temporary file: {}", e.getMessage());
            throw new RuntimeException("Failed to create temporary file", e);
        }
    }

    /**
     * Get current working directory
     */
    public static String getCurrentWorkingDirectory() {
        return System.getProperty("user.dir");
    }

    /**
     * Get user home directory
     */
    public static String getUserHomeDirectory() {
        return System.getProperty("user.home");
    }
}
