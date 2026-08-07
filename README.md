# Currency Converter API

REST API для конвертации валют на Spring Boot 3 / Java 21. Курсы берутся с бесплатного
[Frankfurter API](https://frankfurter.dev) (данные Европейского центрального банка) и кэшируются
в памяти на 1 час. Базы данных нет — только stateless REST-сервис.

## Стек

| Технология | Версия / примечание |
|---|---|
| Java | 21 |
| Spring Boot | 3.3.5 (Web, Validation, Cache) |
| WebClient | `spring-boot-starter-webflux`, таймауты из `application.yml` |
| Кэш | Caffeine (in-memory), TTL 1 час |
| Lombok | конструкторы и логгеры |
| SpringDoc OpenAPI | 2.6.0, Swagger UI |
| Maven | wrapper (`mvnw` / `mvnw.cmd`) |

## Быстрый старт

```bash
./mvnw spring-boot:run
```

На Windows:

```bash
mvnw.cmd spring-boot:run
```

Приложение поднимется на `http://localhost:8080`.

Сборка исполняемого jar:

```bash
./mvnw clean package
```

```bash
java -jar target/currency-converter-api-1.0.0.jar
```

## Swagger UI

* Swagger UI — <http://localhost:8080/swagger-ui.html>
* OpenAPI JSON — <http://localhost:8080/v3/api-docs>

## Эндпоинты

### `GET /api/v1/currencies`

Список всех поддерживаемых валютных кодов.

```bash
curl http://localhost:8080/api/v1/currencies
```

```bash
http GET localhost:8080/api/v1/currencies
```

```json
{
  "count": 30,
  "codes": ["AUD", "BGN", "BRL", "CAD", "..."],
  "currencies": {
    "AUD": "Australian Dollar",
    "USD": "United States Dollar"
  }
}
```

### `GET /api/v1/convert`

Конвертация суммы между двумя валютами.

| Параметр | Тип | Обязательный | Правила |
|---|---|---|---|
| `from` | string | да | 3-буквенный код валюты (регистр не важен) |
| `to` | string | да | 3-буквенный код валюты (регистр не важен) |
| `amount` | number | да | строго больше 0, до 6 знаков после запятой |

```bash
curl "http://localhost:8080/api/v1/convert?from=USD&to=EUR&amount=100"
```

```bash
http GET localhost:8080/api/v1/convert from==USD to==EUR amount==100
```

```json
{
  "from": "USD",
  "to": "EUR",
  "amount": 100,
  "rate": 0.86693,
  "result": 86.6930,
  "rateDate": "2026-08-07"
}
```

Результат округляется до 4 знаков после запятой (`HALF_UP`).

## Ошибки

Все ошибки возвращаются одним форматом (`ErrorResponse`):

```bash
curl "http://localhost:8080/api/v1/convert?from=USD&to=EUR&amount=-100"
```

```json
{
  "timestamp": "2026-08-07T23:45:42.920+03:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Request parameters are invalid",
  "path": "/api/v1/convert",
  "details": [
    { "field": "amount", "rejectedValue": -100, "message": "must be greater than 0" }
  ]
}
```

| Ситуация | Код |
|---|---|
| Невалидный формат параметра (`from=US`, `amount=abc`, `amount<=0`, пропущенный параметр) | `400` + список `details` |
| Валюта корректна по формату, но не поддерживается провайдером (`to=XYZ`) | `400` |
| Неизвестный путь | `404` |
| Внешний API недоступен, ответил ошибкой или пустым телом (таймаут, 5xx) | `503` |
| Всё остальное | `500` |

Примеры:

```bash
curl "http://localhost:8080/api/v1/convert?from=USD&to=XYZ&amount=10"
```

```bash
curl "http://localhost:8080/api/v1/convert?from=US&to=EUR&amount=10"
```

## Архитектура

```
controller  CurrencyController        HTTP, валидация DTO, OpenAPI-аннотации
    ↓
service     CurrencyService           бизнес-логика: нормализация кодов, проверка
                                      поддерживаемых валют, арифметика
            ExchangeRateProvider      @Cacheable-слой (курсы + справочник валют)
    ↓
client      FrankfurterClient         WebClient, маппинг сетевых сбоев в ExternalApiException
```

```
src/main/java/com/example/currencyconverter
├── CurrencyConverterApplication.java
├── client/       FrankfurterClient + client/dto/FrankfurterRatesResponse
├── config/       WebClientConfig, CacheConfig, OpenApiConfig, *Properties
├── controller/   CurrencyController
├── dto/          ConversionRequest, ConversionResponse, CurrenciesResponse, ErrorResponse
├── exception/    GlobalExceptionHandler, ExternalApiException, CurrencyNotSupportedException
└── service/      CurrencyService, ExchangeRateProvider, ExchangeRate
```

`ExchangeRateProvider` вынесен в отдельный бин намеренно: `@Cacheable` работает через
Spring-прокси, поэтому вызов кэшируемого метода изнутри того же класса кэш бы не задействовал.

## Кэширование

Caffeine, два кэша с TTL 1 час (`expireAfterWrite`):

* `currencies` — справочник поддерживаемых валют;
* `rates` — курс одной валютной пары, ключ `USD->EUR`.

Кэшируется курс, а не пара «курс + сумма»: сумма в ключе раздувала бы кэш, а результат
конвертации при том же курсе детерминирован. Повторный `GET /api/v1/convert` в течение часа
не ходит во внешний API вообще.

## Конфигурация

`src/main/resources/application.yml`:

```yaml
external:
  frankfurter:
    base-url: https://api.frankfurter.dev/v1
    connect-timeout: 3s
    read-timeout: 5s

app:
  cache:
    ttl: 1h
    maximum-size: 1000
```

Старый хост `https://api.frankfurter.app` отдаёт постоянный редирект (301) на
`https://api.frankfurter.dev/v1`; WebClient настроен следовать редиректам, поэтому оба варианта
`base-url` рабочие. Переопределить можно как обычно, например:

```bash
java -jar target/currency-converter-api-1.0.0.jar --external.frankfurter.read-timeout=10s
```

## Тесты

```bash
./mvnw test
```

* `CurrencyServiceTest` — юнит-тесты бизнес-логики на моках (конвертация, округление,
  нормализация регистра, неподдерживаемые валюты, проброс сбоев провайдера);
* `ExchangeRateProviderTest` — юнит-тесты маппинга ответа провайдера и граничных случаев;
* `CurrencyConverterIntegrationTest` — интеграционный тест (`@SpringBootTest` + `MockMvc`)
  с замоканным HTTP-клиентом: маршруты, JSON, валидация, формат ошибок, работа кэша, OpenAPI.

## Лицензия

MIT.
