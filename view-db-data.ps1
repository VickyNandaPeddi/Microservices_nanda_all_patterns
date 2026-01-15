# view-db-data.ps1
# This script opens the H2 consoles for all microservices in your default browser.
# Usage: .\view-db-data.ps1

$databases = @(
    @{ name = "Order Service DB";     url = "http://localhost:8083/h2-console"; jdbc = "jdbc:h2:mem:order-db" },
    @{ name = "Product Service DB";   url = "http://localhost:8081/h2-console"; jdbc = "jdbc:h2:mem:product-db" },
    @{ name = "Inventory Service DB"; url = "http://localhost:8082/h2-console"; jdbc = "jdbc:h2:mem:inventory-db" }
)

Write-Host "=== Microservices Database Viewer ===" -ForegroundColor Cyan
Write-Host "Opening H2 consoles in your browser..."

foreach ($db in $databases) {
    Write-Host "Opening [$($db.name)]..." -NoNewline
    Start-Process "$($db.url)"
    Write-Host " [OK]" -ForegroundColor Green
    Write-Host "  -> JDBC URL: $($db.jdbc)" -ForegroundColor Gray
}

Write-Host "`nInstructions:" -ForegroundColor Yellow
Write-Host "1. When the browser opens, paste the JDBC URL into the 'JDBC URL' field."
Write-Host "2. Click 'Connect' (Pass/User as configured in application.properties)."
Write-Host "3. Run 'SELECT * FROM <TABLE_NAME>;' to see your data."
