FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY src ./src
COPY web ./web
RUN mkdir -p out && javac -d out $(find src -name "*.java")
EXPOSE 8080
CMD ["java", "-cp", "out", "com.railway.ui.WebApp"]
