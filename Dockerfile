FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
RUN chmod +x scripts/*.sh && ./scripts/build.sh
EXPOSE 8080
CMD ["java", "-jar", "build/mini-windows.jar", "server"]
