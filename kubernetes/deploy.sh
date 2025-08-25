#!/bin/bash

# Kubernetes Deployment Script for Backend Automation Framework
# This script deploys the entire automation framework to Kubernetes

set -e

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Configuration
NAMESPACE="backend-automation"
DOCKER_IMAGE="backend-automation-framework:latest"
KUBECONFIG_PATH=${KUBECONFIG:-~/.kube/config}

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
    log "Checking prerequisites..."
    
    # Check if kubectl is installed
    if ! command -v kubectl &> /dev/null; then
        error "kubectl is not installed. Please install kubectl first."
        exit 1
    fi
    
    # Check if Docker is running
    if ! docker info &> /dev/null; then
        error "Docker is not running. Please start Docker first."
        exit 1
    fi
    
    # Check kubectl connection
    if ! kubectl cluster-info &> /dev/null; then
        error "Cannot connect to Kubernetes cluster. Please check your kubeconfig."
        exit 1
    fi
    
    success "All prerequisites met"
}

# Build Docker image
build_docker_image() {
    log "Building Docker image..."
    
    cd ..
    docker build -t $DOCKER_IMAGE -f docker/Dockerfile .
    
    if [ $? -eq 0 ]; then
        success "Docker image built successfully"
    else
        error "Failed to build Docker image"
        exit 1
    fi
    
    cd kubernetes
}

# Create namespace
create_namespace() {
    log "Creating namespace..."
    
    if kubectl get namespace $NAMESPACE &> /dev/null; then
        warn "Namespace $NAMESPACE already exists"
    else
        kubectl apply -f namespace.yaml
        success "Namespace created"
    fi
}

# Deploy configurations
deploy_configs() {
    log "Deploying configurations..."
    
    # Apply secrets first
    kubectl apply -f secrets.yaml
    success "Secrets applied"
    
    # Apply configmaps
    kubectl apply -f configmap.yaml
    success "ConfigMaps applied"
    
    # Apply RBAC
    kubectl apply -f rbac.yaml
    success "RBAC configurations applied"
}

# Deploy PostgreSQL
deploy_postgres() {
    log "Deploying PostgreSQL..."
    
    kubectl apply -f postgres-deployment.yaml
    success "PostgreSQL deployment applied"
    
    # Wait for PostgreSQL to be ready
    log "Waiting for PostgreSQL to be ready..."
    kubectl wait --for=condition=available --timeout=300s deployment/postgres -n $NAMESPACE
    success "PostgreSQL is ready"
}

# Deploy automation framework
deploy_automation() {
    log "Deploying automation framework..."
    
    kubectl apply -f automation-deployment.yaml
    success "Automation framework deployment applied"
    
    # Wait for deployment to be ready
    log "Waiting for automation framework to be ready..."
    kubectl wait --for=condition=available --timeout=300s deployment/backend-automation -n $NAMESPACE
    success "Automation framework is ready"
}

# Deploy test jobs
deploy_jobs() {
    log "Deploying test jobs..."
    
    kubectl apply -f jobs.yaml
    success "Test jobs applied"
}

# Verify deployment
verify_deployment() {
    log "Verifying deployment..."
    
    echo ""
    log "Namespace status:"
    kubectl get namespace $NAMESPACE
    
    echo ""
    log "Pods status:"
    kubectl get pods -n $NAMESPACE
    
    echo ""
    log "Services status:"
    kubectl get services -n $NAMESPACE
    
    echo ""
    log "Deployments status:"
    kubectl get deployments -n $NAMESPACE
    
    echo ""
    log "PVCs status:"
    kubectl get pvc -n $NAMESPACE
    
    # Check if all pods are running
    log "Checking pod health..."
    FAILED_PODS=$(kubectl get pods -n $NAMESPACE --field-selector=status.phase!=Running --no-headers 2>/dev/null | wc -l)
    
    if [ $FAILED_PODS -eq 0 ]; then
        success "All pods are running successfully"
    else
        warn "Some pods are not running. Check the status above."
    fi
}

# Get access information
get_access_info() {
    log "Getting access information..."
    
    echo ""
    echo "=== Access Information ==="
    
    # Get automation service endpoint
    AUTOMATION_SERVICE=$(kubectl get svc automation-service -n $NAMESPACE -o jsonpath='{.spec.clusterIP}')
    echo "Automation Service: http://$AUTOMATION_SERVICE:8080"
    
    # Get postgres service endpoint
    POSTGRES_SERVICE=$(kubectl get svc postgres-service -n $NAMESPACE -o jsonpath='{.spec.clusterIP}')
    echo "PostgreSQL Service: $POSTGRES_SERVICE:5432"
    
    echo ""
    echo "=== Port Forward Commands ==="
    echo "kubectl port-forward svc/automation-service 8080:8080 -n $NAMESPACE"
    echo "kubectl port-forward svc/postgres-service 5432:5432 -n $NAMESPACE"
    
    echo ""
    echo "=== Useful Commands ==="
    echo "View logs: kubectl logs -f deployment/backend-automation -n $NAMESPACE"
    echo "View postgres logs: kubectl logs -f deployment/postgres -n $NAMESPACE"
    echo "Get pod shell: kubectl exec -it deployment/backend-automation -n $NAMESPACE -- /bin/bash"
    echo "Run smoke tests: kubectl create job --from=cronjob/automation-scheduled-tests manual-test-$(date +%s) -n $NAMESPACE"
}

# Run smoke tests
run_smoke_tests() {
    log "Running smoke tests..."
    
    # Create a job from the smoke test template
    TEST_JOB_NAME="smoke-test-$(date +%s)"
    
    cat <<EOF | kubectl apply -f -
apiVersion: batch/v1
kind: Job
metadata:
  name: $TEST_JOB_NAME
  namespace: $NAMESPACE
spec:
  ttlSecondsAfterFinished: 600
  template:
    metadata:
      labels:
        app: backend-automation
        test-type: smoke
    spec:
      serviceAccountName: automation-service-account
      restartPolicy: Never
      containers:
      - name: smoke-tests
        image: $DOCKER_IMAGE
        command: ["/entrypoint.sh", "smoke"]
        env:
        - name: DB_HOST
          valueFrom:
            configMapKeyRef:
              name: automation-config
              key: DB_HOST
        - name: DB_PASSWORD
          valueFrom:
            secretKeyRef:
              name: automation-secrets
              key: DB_PASSWORD
        - name: TEST_ENVIRONMENT
          value: "kubernetes"
        volumeMounts:
        - name: reports-volume
          mountPath: /app/reports
      volumes:
      - name: reports-volume
        persistentVolumeClaim:
          claimName: reports-pvc
EOF

    log "Smoke test job '$TEST_JOB_NAME' created. Monitoring progress..."
    
    # Wait for job to complete
    kubectl wait --for=condition=complete --timeout=300s job/$TEST_JOB_NAME -n $NAMESPACE
    
    # Get job status
    JOB_STATUS=$(kubectl get job $TEST_JOB_NAME -n $NAMESPACE -o jsonpath='{.status.conditions[0].type}')
    
    if [ "$JOB_STATUS" = "Complete" ]; then
        success "Smoke tests completed successfully"
    else
        warn "Smoke tests may have failed. Check logs with:"
        echo "kubectl logs job/$TEST_JOB_NAME -n $NAMESPACE"
    fi
}

# Cleanup function
cleanup() {
    log "Cleaning up..."
    
    read -p "Are you sure you want to delete the entire $NAMESPACE namespace? (y/N): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        kubectl delete namespace $NAMESPACE
        success "Namespace $NAMESPACE deleted"
    else
        log "Cleanup cancelled"
    fi
}

# Help function
show_help() {
    echo "Backend Automation Framework - Kubernetes Deployment Script"
    echo ""
    echo "Usage: $0 [COMMAND]"
    echo ""
    echo "Commands:"
    echo "  deploy     Deploy the complete automation framework (default)"
    echo "  build      Build Docker image only"
    echo "  verify     Verify existing deployment"
    echo "  test       Run smoke tests"
    echo "  info       Get access information"
    echo "  cleanup    Delete the entire deployment"
    echo "  help       Show this help message"
    echo ""
    echo "Environment Variables:"
    echo "  KUBECONFIG    Path to kubeconfig file (default: ~/.kube/config)"
    echo ""
    echo "Examples:"
    echo "  $0 deploy          # Deploy everything"
    echo "  $0 build           # Build Docker image only"
    echo "  $0 test            # Run smoke tests"
    echo "  KUBECONFIG=/path/to/config $0 deploy"
}

# Main execution
main() {
    local command=${1:-deploy}
    
    case $command in
        "deploy")
            check_prerequisites
            build_docker_image
            create_namespace
            deploy_configs
            deploy_postgres
            deploy_automation
            deploy_jobs
            verify_deployment
            get_access_info
            echo ""
            success "Deployment completed successfully!"
            ;;
        "build")
            check_prerequisites
            build_docker_image
            ;;
        "verify")
            verify_deployment
            ;;
        "test")
            run_smoke_tests
            ;;
        "info")
            get_access_info
            ;;
        "cleanup")
            cleanup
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
