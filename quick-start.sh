#!/bin/bash

# Quick Start Script for Backend Automation Framework
# This script helps you get started with the framework quickly

set -e

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Functions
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

# Welcome message
welcome() {
    echo -e "${GREEN}"
    echo "╔═══════════════════════════════════════════════════════════════╗"
    echo "║                                                               ║"
    echo "║    🚀 Backend Automation Framework - Quick Start              ║"
    echo "║                                                               ║"
    echo "║    Enterprise-level API automation framework                  ║"
    echo "║    Built with Java, RestAssured, TestNG & PostgreSQL         ║"
    echo "║                                                               ║"
    echo "╚═══════════════════════════════════════════════════════════════╝"
    echo -e "${NC}"
}

# Check prerequisites
check_prerequisites() {
    log "Checking prerequisites..."
    
    local missing_tools=()
    
    # Check Java
    if ! command -v java &> /dev/null; then
        missing_tools+=("Java 11+")
    else
        JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2)
        log "Java version: $JAVA_VERSION"
    fi
    
    # Check Maven
    if ! command -v mvn &> /dev/null; then
        missing_tools+=("Maven 3.6+")
    else
        MVN_VERSION=$(mvn -version | head -n 1)
        log "Maven version: $MVN_VERSION"
    fi
    
    # Check Docker (optional)
    if ! command -v docker &> /dev/null; then
        warn "Docker not found (optional for containerized execution)"
    else
        DOCKER_VERSION=$(docker --version)
        log "Docker version: $DOCKER_VERSION"
    fi
    
    if [ ${#missing_tools[@]} -gt 0 ]; then
        error "Missing required tools: ${missing_tools[*]}"
        echo ""
        echo "Please install the missing tools and run this script again."
        echo ""
        echo "Installation guides:"
        echo "- Java: https://adoptium.net/"
        echo "- Maven: https://maven.apache.org/install.html"
        echo "- Docker: https://docs.docker.com/get-docker/"
        exit 1
    fi
    
    success "All prerequisites are met"
}

# Setup environment
setup_environment() {
    log "Setting up environment..."
    
    # Create necessary directories
    mkdir -p logs
    mkdir -p reports
    mkdir -p target
    
    # Copy configuration template if not exists
    if [ ! -f src/test/resources/config/application.properties ]; then
        log "Creating default configuration..."
        cat > src/test/resources/config/application.properties << EOF
# Backend Automation Framework Configuration
default.environment=dev

# Database Configuration (Update with your PostgreSQL details)
db.url=jdbc:postgresql://localhost:5432/automation_test
db.user=test_user
db.password=test_password
db.max.pool.size=10

# API Configuration (Update with your API details)
api.base.url=https://api.example.com
api.timeout=30000
api.max.retries=3

# Test Configuration
test.parallel.execution=true
test.thread.count=5
test.response.timeout=5000
test.extent.enabled=true
EOF
        success "Configuration file created"
    else
        log "Configuration file already exists"
    fi
    
    success "Environment setup completed"
}

# Compile project
compile_project() {
    log "Compiling project..."
    
    mvn clean compile test-compile -q
    
    if [ $? -eq 0 ]; then
        success "Project compiled successfully"
    else
        error "Project compilation failed"
        exit 1
    fi
}

# Run sample tests
run_sample_tests() {
    log "Running sample tests..."
    
    echo ""
    echo "Select which tests to run:"
    echo "1. Smoke tests (quick validation)"
    echo "2. Unit tests"
    echo "3. Integration tests (requires API and DB)"
    echo "4. All tests"
    echo "5. Skip tests"
    echo ""
    read -p "Enter your choice (1-5): " choice
    
    case $choice in
        1)
            log "Running smoke tests..."
            mvn test -Dgroups=smoke -Denvironment=dev
            ;;
        2)
            log "Running unit tests..."
            mvn test -Dtest="**/*Test" -DfailIfNoTests=false
            ;;
        3)
            log "Running integration tests..."
            warn "Make sure your API and database are running"
            mvn test -Dgroups=integration -Denvironment=dev
            ;;
        4)
            log "Running all tests..."
            mvn test
            ;;
        5)
            log "Skipping tests"
            ;;
        *)
            warn "Invalid choice, skipping tests"
            ;;
    esac
}

# Generate reports
generate_reports() {
    log "Generating test reports..."
    
    # Reports are automatically generated by ExtentReports
    if [ -f "target/extent-reports/ExtentSpark.html" ]; then
        success "ExtentReports generated at: target/extent-reports/ExtentSpark.html"
    else
        warn "ExtentReports not found - check test execution"
    fi
    
    # Show TestNG reports location
    if [ -d "target/surefire-reports" ]; then
        success "TestNG reports available at: target/surefire-reports"
    fi
}

# Show next steps
show_next_steps() {
    echo ""
    success "🎉 Quick start completed successfully!"
    echo ""
    echo "📋 Next Steps:"
    echo ""
    echo "1. 📝 Update Configuration:"
    echo "   - Edit: src/test/resources/config/application.properties"
    echo "   - Set your API URLs and database connections"
    echo ""
    echo "2. 🧪 Write Your Tests:"
    echo "   - Add test classes in: src/test/java/com/automation/integration/"
    echo "   - Use existing examples as templates"
    echo ""
    echo "3. 🏃 Run Tests:"
    echo "   - Smoke tests: mvn test -Dgroups=smoke"
    echo "   - All tests: mvn test"
    echo "   - Custom suite: mvn test -Dsurefire.suiteXmlFiles=src/test/resources/parallel-testng.xml"
    echo ""
    echo "4. 🐳 Docker Deployment:"
    echo "   - cd docker && docker-compose up -d"
    echo ""
    echo "5. ☸️ Kubernetes Deployment:"
    echo "   - cd kubernetes && ./deploy.sh deploy"
    echo ""
    echo "6. 📊 View Reports:"
    if [ -f "target/extent-reports/ExtentSpark.html" ]; then
        echo "   - ExtentReports: open target/extent-reports/ExtentSpark.html"
    fi
    echo "   - TestNG: open target/surefire-reports/index.html"
    echo ""
    echo "📚 Documentation:"
    echo "   - README.md: Complete framework documentation"
    echo "   - Wiki: https://github.com/your-org/backend-automation-framework/wiki"
    echo ""
    echo "🆘 Need Help?"
    echo "   - Issues: https://github.com/your-org/backend-automation-framework/issues"
    echo "   - Discussions: https://github.com/your-org/backend-automation-framework/discussions"
    echo ""
    echo "Happy Testing! 🚀"
}

# Main execution
main() {
    welcome
    
    echo ""
    log "Starting Backend Automation Framework quick setup..."
    echo ""
    
    check_prerequisites
    echo ""
    
    setup_environment
    echo ""
    
    compile_project
    echo ""
    
    run_sample_tests
    echo ""
    
    generate_reports
    echo ""
    
    show_next_steps
}

# Execute main function
main "$@"
