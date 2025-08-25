#!/bin/bash

# Maven Repository Deployment Script for Backend Automation Framework
# This script handles deployment to Maven repositories with proper versioning

set -e

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Configuration
ARTIFACT_ID="backend-automation-framework"
GROUP_ID="com.automation"
CURRENT_VERSION=$(mvn help:evaluate -Dexpression=project.version -q -DforceStdout)
SNAPSHOT_REPO_URL="https://oss.sonatype.org/content/repositories/snapshots"
RELEASE_REPO_URL="https://oss.sonatype.org/service/local/staging/deploy/maven2"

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

# Check prerequisites
check_prerequisites() {
    log "Checking prerequisites for Maven deployment..."
    
    # Check if Maven is installed
    if ! command -v mvn &> /dev/null; then
        error "Maven is not installed. Please install Maven first."
        exit 1
    fi
    
    # Check Maven version
    MVN_VERSION=$(mvn -version | head -n 1)
    log "Using Maven: $MVN_VERSION"
    
    # Check if GPG is available for signing
    if ! command -v gpg &> /dev/null; then
        warn "GPG is not installed. Artifact signing will be skipped."
        warn "For production releases, please install GPG and configure signing."
    fi
    
    # Check if settings.xml exists
    if [ ! -f ~/.m2/settings.xml ]; then
        warn "Maven settings.xml not found at ~/.m2/settings.xml"
        warn "Repository authentication may fail."
    fi
    
    success "Prerequisites check completed"
}

# Validate project structure
validate_project() {
    log "Validating project structure..."
    
    # Check if pom.xml exists
    if [ ! -f pom.xml ]; then
        error "pom.xml not found in current directory"
        exit 1
    fi
    
    # Check if source code exists
    if [ ! -d src/main/java ]; then
        error "Source directory src/main/java not found"
        exit 1
    fi
    
    # Check if test code exists
    if [ ! -d src/test/java ]; then
        warn "Test directory src/test/java not found"
    fi
    
    success "Project structure validation completed"
}

# Clean and compile
clean_compile() {
    log "Cleaning and compiling project..."
    
    mvn clean compile test-compile
    
    if [ $? -eq 0 ]; then
        success "Project compiled successfully"
    else
        error "Project compilation failed"
        exit 1
    fi
}

# Run tests
run_tests() {
    log "Running tests..."
    
    # Run only unit tests for deployment validation
    mvn test -Dtest="**/*Test" -DfailIfNoTests=false
    
    if [ $? -eq 0 ]; then
        success "Tests passed successfully"
    else
        error "Tests failed. Deployment aborted."
        exit 1
    fi
}

# Generate documentation
generate_docs() {
    log "Generating documentation..."
    
    # Generate Javadoc
    mvn javadoc:javadoc javadoc:jar
    
    # Generate source jar
    mvn source:jar
    
    if [ $? -eq 0 ]; then
        success "Documentation generated successfully"
    else
        warn "Documentation generation failed, continuing..."
    fi
}

# Update version
update_version() {
    local new_version=$1
    local update_type=$2
    
    if [ -z "$new_version" ]; then
        case $update_type in
            "major")
                new_version=$(echo $CURRENT_VERSION | awk -F. '{print ($1+1)".0.0"}')
                ;;
            "minor")
                new_version=$(echo $CURRENT_VERSION | awk -F. '{print $1".("$2+1").0"}')
                ;;
            "patch")
                new_version=$(echo $CURRENT_VERSION | awk -F. '{print $1"."$2".("$3+1")"}' | sed 's/-SNAPSHOT//')
                ;;
            *)
                error "Invalid update type. Use: major, minor, patch, or provide explicit version"
                exit 1
                ;;
        esac
    fi
    
    log "Updating version from $CURRENT_VERSION to $new_version"
    
    # Update version in pom.xml
    mvn versions:set -DnewVersion=$new_version -DgenerateBackupPoms=false
    
    if [ $? -eq 0 ]; then
        success "Version updated to $new_version"
        CURRENT_VERSION=$new_version
    else
        error "Version update failed"
        exit 1
    fi
}

# Create release tag
create_git_tag() {
    local version=$1
    
    if command -v git &> /dev/null && [ -d .git ]; then
        log "Creating Git tag for version $version"
        
        git add pom.xml
        git commit -m "Release version $version" || true
        git tag -a "v$version" -m "Release version $version"
        
        success "Git tag v$version created"
    else
        warn "Git not available or not a Git repository. Skipping tag creation."
    fi
}

# Deploy to snapshot repository
deploy_snapshot() {
    log "Deploying SNAPSHOT version to repository..."
    
    if [[ $CURRENT_VERSION != *"SNAPSHOT"* ]]; then
        error "Current version $CURRENT_VERSION is not a SNAPSHOT version"
        error "Use deploy-release for release versions"
        exit 1
    fi
    
    mvn clean deploy -DskipTests=true
    
    if [ $? -eq 0 ]; then
        success "SNAPSHOT deployed successfully to repository"
    else
        error "SNAPSHOT deployment failed"
        exit 1
    fi
}

# Deploy to release repository
deploy_release() {
    log "Deploying RELEASE version to repository..."
    
    if [[ $CURRENT_VERSION == *"SNAPSHOT"* ]]; then
        error "Current version $CURRENT_VERSION is a SNAPSHOT version"
        error "Use update-version to create a release version first"
        exit 1
    fi
    
    # Clean build with all artifacts
    mvn clean deploy -P release -DskipTests=true
    
    if [ $? -eq 0 ]; then
        success "Release deployed successfully to repository"
        log "Artifacts uploaded to staging repository"
        log "Please login to repository manager to release the staged artifacts"
    else
        error "Release deployment failed"
        exit 1
    fi
}

# Deploy to local repository
deploy_local() {
    log "Installing to local Maven repository..."
    
    mvn clean install -DskipTests=true
    
    if [ $? -eq 0 ]; then
        success "Artifacts installed to local Maven repository"
        log "Local installation path: ~/.m2/repository/$GROUP_ID/$ARTIFACT_ID/$CURRENT_VERSION/"
    else
        error "Local installation failed"
        exit 1
    fi
}

# Validate deployment
validate_deployment() {
    local repo_type=$1
    
    log "Validating deployment..."
    
    case $repo_type in
        "local")
            LOCAL_PATH="$HOME/.m2/repository/$(echo $GROUP_ID | tr '.' '/')/$ARTIFACT_ID/$CURRENT_VERSION"
            if [ -f "$LOCAL_PATH/$ARTIFACT_ID-$CURRENT_VERSION.jar" ]; then
                success "Local deployment validated"
                log "Jar location: $LOCAL_PATH/$ARTIFACT_ID-$CURRENT_VERSION.jar"
            else
                error "Local deployment validation failed"
                exit 1
            fi
            ;;
        "snapshot"|"release")
            log "Remote repository validation requires manual verification"
            log "Check repository manager or use dependency in another project"
            ;;
    esac
}

# Generate dependency snippet
generate_dependency_snippet() {
    log "Generating dependency snippet for consumers..."
    
    cat > dependency-snippet.xml << EOF
<!-- Add this dependency to your pom.xml -->
<dependency>
    <groupId>$GROUP_ID</groupId>
    <artifactId>$ARTIFACT_ID</artifactId>
    <version>$CURRENT_VERSION</version>
</dependency>

<!-- For Gradle projects, add this to build.gradle -->
// implementation '$GROUP_ID:$ARTIFACT_ID:$CURRENT_VERSION'
// testImplementation '$GROUP_ID:$ARTIFACT_ID:$CURRENT_VERSION'
EOF

    success "Dependency snippet generated in dependency-snippet.xml"
    cat dependency-snippet.xml
}

# Show help
show_help() {
    echo "Backend Automation Framework - Maven Deployment Script"
    echo ""
    echo "Usage: $0 [COMMAND] [OPTIONS]"
    echo ""
    echo "Commands:"
    echo "  local              Install to local Maven repository"
    echo "  snapshot          Deploy SNAPSHOT to remote repository"
    echo "  release           Deploy release to remote repository"
    echo "  update-version    Update project version"
    echo "  validate          Validate project without deployment"
    echo "  dependency        Generate dependency snippet"
    echo "  help              Show this help message"
    echo ""
    echo "Version Update Options:"
    echo "  --version VERSION Set specific version"
    echo "  --major           Increment major version"
    echo "  --minor           Increment minor version"
    echo "  --patch           Increment patch version"
    echo ""
    echo "Examples:"
    echo "  $0 local                        # Install to local repository"
    echo "  $0 update-version --patch       # Update patch version"
    echo "  $0 update-version --version 2.0.0  # Set specific version"
    echo "  $0 snapshot                     # Deploy snapshot"
    echo "  $0 release                      # Deploy release"
    echo ""
    echo "Current Version: $CURRENT_VERSION"
}

# Main execution
main() {
    local command=${1:-help}
    local version_arg=$2
    local version_type=$3
    
    case $command in
        "local")
            check_prerequisites
            validate_project
            clean_compile
            run_tests
            generate_docs
            deploy_local
            validate_deployment "local"
            generate_dependency_snippet
            ;;
        "snapshot")
            check_prerequisites
            validate_project
            clean_compile
            run_tests
            generate_docs
            deploy_snapshot
            validate_deployment "snapshot"
            generate_dependency_snippet
            ;;
        "release")
            check_prerequisites
            validate_project
            clean_compile
            run_tests
            generate_docs
            deploy_release
            create_git_tag "$CURRENT_VERSION"
            validate_deployment "release"
            generate_dependency_snippet
            ;;
        "update-version")
            check_prerequisites
            case $version_arg in
                "--version")
                    update_version "$version_type"
                    ;;
                "--major"|"--minor"|"--patch")
                    update_version "" "${version_arg#--}"
                    ;;
                *)
                    error "Invalid version update option"
                    show_help
                    exit 1
                    ;;
            esac
            ;;
        "validate")
            check_prerequisites
            validate_project
            clean_compile
            run_tests
            success "Project validation completed successfully"
            ;;
        "dependency")
            generate_dependency_snippet
            ;;
        "help")
            show_help
            ;;
        *)
            error "Unknown command: $command"
            show_help
            exit 1
            ;;
    esac
}

# Execute main function
main "$@"
