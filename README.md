# adjacent-emulator

Kafka stub that reads JSON messages from `TestTopicIn`, extracts `transaction_name`, routes them to `TestTopicOut` or `TestTopicRs`, and supports configurable delay. All routing rules can be changed at runtime without restart.

| Port | 9094 (default, configurable via `server.port`) |

## Message flow

```
TestTopicIn ──→ consumer reads JSON ──→ resolve target topic by transaction_name ──→ produce to TestTopicOut or TestTopicRs
                                                         │
                                                         └── optional delay (delayMs)
```

## Routing logic

1. Consumer reads JSON from `TestTopicIn`
2. Extracts `transaction_name` from the JSON body
3. Resolves target topic:
   - `transaction_name` in `rsTransactions` → `TestTopicRs`
   - `transaction_name` in `outTransactions` → `TestTopicOut`
   - Otherwise → `defaultTopic`
4. If `delayMs > 0`, message is produced after the delay

## Configuration (application.properties)

### Kafka topics

| Property | Default |
|---|---|
| `app.kafka.topic-in` | `TestTopicIn` |
| `app.kafka.topic-out` | `TestTopicOut` |
| `app.kafka.topic-rs` | `TestTopicRs` |
| `spring.kafka.bootstrap-servers` | `141.8.198.162:9092` |
| `spring.kafka.consumer.group-id` | `adjacent-emulator-group` |

### Routing defaults

| Property | Default |
|---|---|
| `app.routing.out-transactions` | _(empty)_ |
| `app.routing.rs-transactions` | `prepared,error,execute` |
| `app.routing.default-topic` | `TestTopicRs` |
| `app.routing.delay-ms` | `0` |

Transaction names are comma-separated.

## REST API — change routing at runtime (no restart needed)

### GET `/api/routing`

Returns current routing configuration.

```bash
curl -s http://localhost:9094/api/routing | jq
```

Response:
```json
{
  "outTransactions": "",
  "rsTransactions": "prepared,error,execute",
  "defaultTopic": "TestTopicRs",
  "delayMs": 0
}
```

### POST `/api/routing`

Update routing rules on the fly. Send only the fields you want to change — omitted fields keep their current values.

```bash
# Add a transaction to rsTransactions and set delay
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"rsTransactions":"prepared,error,execute,reversal","delayMs":300}'

# Change default topic only
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"defaultTopic":"TestTopicOut"}'

# Change delay only
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"delayMs":1000}'

# Full reset
curl -X POST http://localhost:9094/api/routing \
  -H 'Content-Type: application/json' \
  -d '{"outTransactions":"payment,refund","rsTransactions":"reversal","defaultTopic":"TestTopicRs","delayMs":500}'
```

## Build & Run

```bash
./mvnw clean package -DskipTests
java -jar target/adjacent-emulator-0.0.1-SNAPSHOT.jar
```

Override settings at startup:

```bash
java -jar target/adjacent-emulator-0.0.1-SNAPSHOT.jar \
  --server.port=9095 \
  --app.routing.out-transactions=payment,refund \
  --app.routing.rs-transactions=reversal \
  --app.routing.delay-ms=1000
```

## Health & Metrics

| Endpoint | Description |
|---|---|
| `GET /actuator/health` | Health check |
| `GET /actuator/prometheus` | Prometheus metrics |