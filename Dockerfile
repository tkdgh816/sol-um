# 솔음 서버 이미지입니다. PaaS가 이 파일로 이미지를 만들어 실행합니다.
# 수록곡 CSV(db/)는 서버가 쓰지 않으므로 이미지에 넣지 않습니다. DB에는 README의 절차로 따로 적재합니다.

FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
# 의존성 내려받기를 소스와 나눠, 소스만 바뀌면 이 층을 다시 쓰게 합니다.
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 10001 solum
COPY --from=build /app/build/libs/*.jar app.jar
USER solum
EXPOSE 8080
# 컨테이너 메모리 한도에 맞춰 힙을 잡습니다.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
