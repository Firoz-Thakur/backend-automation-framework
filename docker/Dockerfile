# Multi-stage Dockerfile for Backend Automation Framework

# Stage 1: Build stage
FROM maven:3.9.4-openjdk-11-slim AS builder

# Set working directory
WORKDIR /app

# Copy pom.xml first for dependency caching
COPY pom.xml .

# Download dependencies (this layer will be cached if pom.xml doesn't change)
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application and run tests
RUN mvn clean compile test-compile -B

# Stage 2: Runtime stage
FROM openjdk:11-jre-slim

# Install required tools
RUN apt-get update && apt-get install -y \
    curl \
    wget \
    vim \
    netcat \
    && rm -rf /var/lib/apt/lists/*

# Create non-root user
RUN groupadd -r automation && useradd -r -g automation automation

# Set working directory
WORKDIR /app

# Copy compiled application from builder stage
COPY --from=builder /app/target ./target
COPY --from=builder /app/src ./src
COPY --from=builder /app/pom.xml .

# Copy Maven for running tests
COPY --from=builder /root/.m2 /home/automation/.m2
RUN chown -R automation:automation /home/automation/.m2

# Install Maven in runtime image
RUN curl -fsSL https://archive.apache.org/dist/maven/maven-3/3.9.4/binaries/apache-maven-3.9.4-bin.tar.gz | tar xzf - -C /opt \
    && ln -s /opt/apache-maven-3.9.4 /opt/maven \
    && ln -s /opt/maven/bin/mvn /usr/local/bin/mvn

# Set environment variables
ENV MAVEN_HOME=/opt/maven
ENV PATH=$PATH:$MAVEN_HOME/bin
ENV JAVA_OPTS="-Xmx2g -Xms512m"

# Create directories for reports and logs
RUN mkdir -p /app/reports /app/logs /app/test-output \
    && chown -R automation:automation /app

# Copy configuration files
COPY docker/scripts/entrypoint.sh /entrypoint.sh
COPY docker/config/logback.xml /app/src/test/resources/logback.xml
COPY src/test/resources/testng.xml /app/testng.xml

# Make entrypoint script executable
RUN chmod +x /entrypoint.sh

# Switch to non-root user
USER automation

# Expose ports for reporting and monitoring
EXPOSE 8080 8090

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/health || exit 1

# Set entrypoint
ENTRYPOINT ["/entrypoint.sh"]

# Default command to run tests
CMD ["test"]
