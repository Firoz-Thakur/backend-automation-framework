#!/bin/bash
set -e

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Logging function
log() {
    echo -e "${BLUE}[$(date +'%Y-%m-%d %H:%M:%S')] $1${NC}"
}

error() {
    echo -e "${RED}[ERROR] $1${NC}" >&2
}

success() {
    echo -e "${GREEN}[SUCCESS] $1${NC}"
}

warn() {
    echo -e "${YELLOW}[WARNING] $1${NC}"
}

# Function to wait for database
wait_for_db() {
    log "Waiting for database to be ready..."
    
    if [ -z "$DB_URL" ]; then
        warn "DB_URL not set, skipping database check"
        return 0
    fi
    
    # Extract host and port from JDBC URL
    DB_HOST=$(echo $DB_URL | sed -n 's/.*\/\/\([^:]*\):.*/\1/p')
    DB_PORT=$(echo $DB_URL | sed -n 's/.*:\([0-9]*\)\/.*/\1/p')
    
    if [ -z "$DB_HOST" ] || [ -z "$DB_PORT" ]; then
        warn "Could not parse database host/port from URL: $DB_URL"
        return 0
    fi
    
    local count=0
    local max_attempts=30
    
    while [ $count -lt $max_attempts ]; do
        if nc -z $DB_HOST $DB_PORT; then
            success "Database is ready!"
            return 0
        fi
        
        count=$((count + 1))
        log "Database not ready yet... (attempt $count/$max_attempts)"
        sleep 2
    done
    
    error "Database failed to become ready after $max_attempts attempts"
    exit 1
}

# Function to wait for API
wait_for_api() {
    log "Waiting for test API to be ready..."
    
    if [ -z "$API_BASE_URL" ]; then
        warn "API_BASE_URL not set, skipping API check"
        return 0
    fi
    
    local count=0
    local max_attempts=30
    
    while [ $count -lt $max_attempts ]; do
        if curl -f "$API_BASE_URL/health" >/dev/null 2>&1; then
            success "Test API is ready!"
            return 0
        fi
        
        count=$((count + 1))
        log "Test API not ready yet... (attempt $count/$max_attempts)"
        sleep 2
    done
    
    warn "Test API not ready, continuing anyway..."
}

# Function to run health check server
start_health_check() {
    log "Starting health check server..."
    
    # Simple health check endpoint
    cat > /tmp/health_server.py << 'EOF'
import http.server
import socketserver
import json
from urllib.parse import urlparse

class HealthHandler(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        if self.path == '/health':
            self.send_response(200)
            self.send_header('Content-type', 'application/json')
            self.end_headers()
            response = {'status': 'healthy', 'service': 'backend-automation-framework'}
            self.wfile.write(json.dumps(response).encode())
        else:
            self.send_response(404)
            self.end_headers()

PORT = 8080
with socketserver.TCPServer(("", PORT), HealthHandler) as httpd:
    print(f"Health check server running on port {PORT}")
    httpd.serve_forever()
EOF
    
    python3 /tmp/health_server.py &
    HEALTH_PID=$!
    log "Health check server started with PID: $HEALTH_PID"
}

# Function to setup test environment
setup_test_environment() {
    log "Setting up test environment..."
    
    # Create necessary directories
    mkdir -p /app/reports/extent-reports
    mkdir -p /app/logs
    mkdir -p /app/test-output
    
    # Set proper permissions
    chmod -R 755 /app/reports
    chmod -R 755 /app/logs
    chmod -R 755 /app/test-output
    
    # Copy test configuration if not exists
    if [ ! -f /app/src/test/resources/config/application.properties ]; then
        mkdir -p /app/src/test/resources/config
        cat > /app/src/test/resources/config/application.properties << EOF
# Database Configuration
db.url=${DB_URL:-jdbc:postgresql://localhost:5432/automation_test}
db.user=${DB_USER:-test_user}
db.password=${DB_PASSWORD:-test_password}
db.max.pool.size=${DB_MAX_POOL_SIZE:-10}

# API Configuration
api.base.url=${API_BASE_URL:-http://localhost:1080}
api.timeout=${API_TIMEOUT:-30000}
api.max.retries=${API_MAX_RETRIES:-3}

# Test Configuration
test.environment=${TEST_ENVIRONMENT:-docker}
test.parallel.execution=${TEST_PARALLEL_EXECUTION:-true}
test.thread.count=${TEST_THREAD_COUNT:-5}
test.response.timeout=${TEST_RESPONSE_TIMEOUT:-5000}

# Reporting
test.extent.enabled=${EXTENT_ENABLED:-true}
EOF
    fi
    
    success "Test environment setup completed"
}

# Function to run tests
run_tests() {
    local test_suite=${1:-"all"}
    local test_groups=${2:-""}
    
    log "Running tests with suite: $test_suite"
    
    # Build Maven command
    local mvn_cmd="mvn clean test"
    
    # Add test suite
    case $test_suite in
        "smoke")
            mvn_cmd="$mvn_cmd -Dgroups=smoke"
            ;;
        "regression")
            mvn_cmd="$mvn_cmd -Dgroups=regression"
            ;;
        "integration")
            mvn_cmd="$mvn_cmd -Dgroups=integration"
            ;;
        "unit")
            mvn_cmd="$mvn_cmd -Dtest=**/*Test"
            ;;
        "all")
            # Run all tests
            ;;
        *)
            mvn_cmd="$mvn_cmd -Dsurefire.suiteXmlFiles=$test_suite"
            ;;
    esac
    
    # Add custom groups if specified
    if [ -n "$test_groups" ]; then
        mvn_cmd="$mvn_cmd -Dgroups=$test_groups"
    fi
    
    # Add system properties
    mvn_cmd="$mvn_cmd -Denvironment=${TEST_ENVIRONMENT:-docker}"
    mvn_cmd="$mvn_cmd -Dparallel.execution=${TEST_PARALLEL_EXECUTION:-true}"
    mvn_cmd="$mvn_cmd -Dthread.count=${TEST_THREAD_COUNT:-5}"
    
    log "Executing: $mvn_cmd"
    
    # Run tests
    if eval $mvn_cmd; then
        success "Tests completed successfully"
        
        # ExtentReports are automatically generated during test execution
        if [ -f "/app/reports/extent-reports/ExtentSpark.html" ]; then
            success "ExtentReports generated successfully"
        fi
        
        return 0
    else
        error "Tests failed"
        return 1
    fi
}

# ExtentReports are generated automatically during test execution
# No additional report generation needed

# Function to cleanup
cleanup() {
    log "Cleaning up..."
    
    # Kill health check server if running
    if [ -n "$HEALTH_PID" ]; then
        kill $HEALTH_PID 2>/dev/null || true
    fi
    
    # Copy reports to persistent volume
    if [ -d "/app/target/surefire-reports" ]; then
        cp -r /app/target/surefire-reports /app/reports/ 2>/dev/null || true
    fi
    
    if [ -d "/app/test-output" ]; then
        cp -r /app/test-output/* /app/reports/ 2>/dev/null || true
    fi
    
    success "Cleanup completed"
}

# Trap cleanup on exit
trap cleanup EXIT

# Main execution
main() {
    local command=${1:-"test"}
    
    log "Starting Backend Automation Framework"
    log "Command: $command"
    log "Environment: ${TEST_ENVIRONMENT:-docker}"
    
    # Start health check server
    start_health_check
    
    # Setup test environment
    setup_test_environment
    
    case $command in
        "test")
            wait_for_db
            wait_for_api
            run_tests "${2:-all}" "${3:-}"
            ;;
        "smoke")
            wait_for_db
            wait_for_api
            run_tests "smoke"
            ;;
        "regression")
            wait_for_db
            wait_for_api
            run_tests "regression"
            ;;
        "integration")
            wait_for_db
            wait_for_api
            run_tests "integration"
            ;;
        "compile")
            log "Compiling project..."
            mvn clean compile test-compile
            ;;
        "shell")
            log "Starting interactive shell..."
            exec /bin/bash
            ;;
        "health")
            log "Running health check..."
            wait_for_db
            wait_for_api
            success "All services are healthy"
            ;;
        *)
            error "Unknown command: $command"
            echo "Available commands: test, smoke, regression, integration, compile, shell, health"
            exit 1
            ;;
    esac
}

# Execute main function with all arguments
main "$@"
