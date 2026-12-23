cd /app/mock/adjacent-emulator
./mvnw clean package -DskipTests



java -jar /app/mock/adjacent-emulator/target/adjacent-emulator-0.0.1-SNAPSHOT.jar --server.port=9094