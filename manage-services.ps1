# manage-services.ps1
# This script manages the lifecycle of your microservices.
# Usage: .\manage-services.ps1

# --- CONFIGURATION ---
# If 'mvn' is not in your PATH, you can set the full path here, e.g., "C:\apache-maven-3.9.6\bin\mvn.cmd"
$mavenExecutable = "C:\Apache-maven-3.9.8\apache-maven-3.9.8\bin\mvn.cmd" 
# ---------------------

Write-Host "=== Microservices Infrastructure ===" -ForegroundColor Cyan
Write-Host "Ensuring Kafka and Zookeeper are running (Docker)..." -NoNewline
docker-compose up -d 2>$null
if ($LASTEXITCODE -ne 0) {
    Write-Host " -> FAILED" -ForegroundColor Red
    Write-Host "WARNING: Docker Compose failed. Please ensure Docker Desktop is running." -ForegroundColor Yellow
} else {
    Write-Host " -> OK" -ForegroundColor Green
}

$services = @(
    @{ name = "Discovery Server"; port = 8761; enabled = $true;  path = "discovery-server" },
    @{ name = "API Gateway";      port = 8080; enabled = $true;  path = "api-gateway" },
    @{ name = "Product Service";  port = 8081; enabled = $true;  path = "product-service" },
    @{ name = "Inventory Service"; port = 8082; enabled = $true;  path = "inventory-service" },
    @{ name = "Order Service";     port = 8083; enabled = $true;  path = "order-service" },
    @{ name = "Notification Svc";  port = 8084; enabled = $true;  path = "notification-service" }
)

Write-Host "=== Microservices Manager ===" -ForegroundColor Cyan

# Check if Maven is available
if (-not (Get-Command $mavenExecutable -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: Maven executable '$mavenExecutable' not found!" -ForegroundColor Red
    Write-Host "Please edit the script and set the `$mavenExecutable variable to your full mvn.cmd path." -ForegroundColor Yellow
    exit
}

foreach ($service in $services) {
    Write-Host "Processing [$($service.name)] on Port $($service.port)..." -NoNewline
    
    # 1. Stop existing process on the port
    try {
        $conn = Get-NetTCPConnection -LocalPort $service.port -ErrorAction SilentlyContinue
        if ($conn) {
            $processId = $conn.OwningProcess[0]
            if ($processId) {
                Write-Host " -> Stopping PID $processId" -ForegroundColor Yellow
                Stop-Process -Id $processId -Force -ErrorAction SilentlyContinue
                Start-Sleep -Seconds 2
            }
        } else {
            Write-Host " -> Already stopped" -ForegroundColor Gray
        }
    } catch {
        Write-Host " -> Error stopping process" -ForegroundColor Red
    }

    # 2. Start if enabled
    if ($service.enabled -eq $true) {
        Write-Host "  Starting $($service.name)..." -ForegroundColor Green
        # Opens a new window for each service so you can see the logs
        Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$($PSScriptRoot)\$($service.path)'; Write-Host 'Starting $($service.name)...'; & '$mavenExecutable' spring-boot:run" -WindowStyle Normal
    } else {
        Write-Host "  [SKIPPING] $($service.name) is disabled." -ForegroundColor Gray
    }
}

Write-Host "`nAll processed! Check the newly opened windows for logs." -ForegroundColor Cyan
