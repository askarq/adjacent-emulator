# adjacent-emulator

Kafka-заглушка: читает JSON-сообщения из `TestTopicIn`, извлекает `transaction_name`, перекладывает в `TestTopicOut` или `TestTopicRs` и поддерживает настраиваемую задержку. Все правила маршрутизации меняются на лету без рестарта.

| Порт | 9094 (по умолчанию, меняется через `server.port`) |

## Поток сообщений

```
TestTopicIn ──→ консьюмер читает JSON ──→ определяет целевой топик по transaction_name ──→ отправляет в TestTopicOut или TestTopicRs
                                                         │
                                                         └── опциональная задержка (delayMs)
```

## Логика маршрутизации

1. Консьюмер читает JSON из `TestTopicIn`
2. Извлекает `transaction_name` из тела сообщения
3. Определяет целевой топик:
   - `transaction_name` есть в `rsTransactions` → `TestTopicRs`
   - `transaction_name` есть в `outTransactions` → `TestTopicOut`
   - Иначе → `defaultTopic`
4. Если `delayMs > 0`, сообщение отправляется после задержки

## Конфигурация (application.properties)

### Kafka-топики

| Свойство | По умолчанию |
|---|---|
| `app.kafka.topic-in` | `TestTopicIn` |
| `app.kafka.topic-out` | `TestTopicOut` |
| `app.kafka.topic-rs` | `TestTopicRs` |
| `spring.kafka.bootstrap-servers` | `141.8.198.162:9092` |
| `spring.kafka.consumer.group-id` | `adjacent-emulator-group` |

### Правила маршрутизации (по умолчанию)

| Свойство | По умолчанию |
|---|---|
| `app.routing.out-transactions` | _(пусто)_ |
| `app.routing.rs-transactions` | `prepared,error,execute` |
| `app.routing.default-topic` | `TestTopicRs` |
| `app.routing.delay-ms` | `0` |

Имена транзакций указываются через запятую.

## REST API — изменение маршрутизации на лету (без рестарта)

### GET `/api/routing`

Возвращает текущие настройки маршрутизации.

```bash
curl -s http://localhost:9094/api/routing | jq
```

Ответ:
```json
{
  "outTransactions": "",
  "rsTransactions": "prepared,error,execute",
  "defaultTopic": "TestTopicRs",
  "delayMs": 0
}
```

### POST `/api/routing`

Изменение правил маршрутизации без рестарта. Можно передать только те поля, которые нужно изменить — остальные сохранят текущие значения.

```bash
# Добавить транзакцию в rsTransactions и задать задержку
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"rsTransactions":"prepared,error,execute,reversal","delayMs":300}'

# Сменить только defaultTopic
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"defaultTopic":"TestTopicOut"}'

# Изменить только задержку
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"delayMs":1000}'

# Полный сброс всех настроек
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"outTransactions":"payment,refund","rsTransactions":"reversal","defaultTopic":"TestTopicRs","delayMs":500}'
```

## Сборка и запуск

```bash
./mvnw clean package -DskipTests
java -jar target/adjacent-emulator-0.0.1-SNAPSHOT.jar
```

Переопределение настроек при запуске:

```bash
java -jar target/adjacent-emulator-0.0.1-SNAPSHOT.jar \
  --server.port=9095 \
  --app.routing.out-transactions=payment,refund \
  --app.routing.rs-transactions=reversal \
  --app.routing.delay-ms=1000
```

## Health и метрики

| Эндпоинт | Описание |
|---|---|
| `GET /actuator/health` | Проверка здоровья |
| `GET /actuator/prometheus` | Prometheus-метрики |