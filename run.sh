# #!/usr/bin/env bash
# set -e

# mkdir -p out
# find src -name "*.java" > sources.txt
# javac -d out @sources.txt
# rm -f sources.txt

# echo "Running unit tests..."
# java -cp out com.railway.tests.ReservationServiceTest

# echo "Starting RailReserve Web Server on http://localhost:8080 ..."
# java -cp out com.railway.ui.WebApp
