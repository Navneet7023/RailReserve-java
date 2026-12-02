# # Windows PowerShell script to compile and run RailReserve on localhost:8080
# $ErrorActionPreference = "Stop"

# New-Item -ItemType Directory -Force -Path out | Out-Null
# $sources = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
# javac -d out $sources

# Write-Host "Running unit tests..." -ForegroundColor Cyan
# java -cp out com.railway.tests.ReservationServiceTest

# Write-Host "Starting RailReserve Web Server on http://localhost:8080 ..." -ForegroundColor Green
# java -cp out com.railway.ui.WebApp
