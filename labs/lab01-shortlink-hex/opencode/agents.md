# Short Link Service — Kotlin / Spring Boot / Maven

## Tech Stack
- Kotlin 2.x, JVM 21
- Spring Boot 4.x
- Maven (`pom.xml`)
- Testing: JUnit 5, Mockito, Test Containers, Spring Boot Test, MockMvc

## Architecture: Hexagonal (Ports & Adapters)

Проект следует гексагональной архитектуре. Зависимости направлены **только внутрь**:
`adapter` → `application` → `domain`. Обратное направление запрещено.

### Слои

- **`domain/`** — бизнес-модель и правила. **Никаких** импортов из `application/`, `adapter/`, Spring, JPA или HTTP-клиентов.
- **`application/`** — use cases и порты (интерфейсы), которые им нужны. Зависит только от `domain/`.
    - `port/in/` — входящие порты (use case-интерфейсы).
    - `port/out/` — исходящие порты (контракты к внешнему миру: репозитории, внешние API).
- **`adapter/`** — конкретные реализации портов.
    - `adapter/in/web/` — REST-контроллеры.
    - `adapter/out/persistence/` — реализации репозиториев (в лабе 1 — in-memory).

### Строгие правила (Agent must enforce)

- **`domain/` не импортирует ничего, кроме Kotlin stdlib.** Никаких `@Entity`, `@Service`, `@Component`, `@RestController` в домене.
- **Контроллеры не содержат бизнес-логики.** Они только принимают HTTP, вызывают входящий порт и возвращают ответ.
- **Новая внешняя зависимость = новый порт в `application/` + новый адаптер.** Существующие адаптеры не меняются без необходимости.
- **DTO отдельно от доменной модели.** Не возвращать доменные объекты из контроллеров.
- **Конструкторная инъекция.** Без `@Autowired` на полях.
- **Единый формат ошибок:** `{"error": "..."}` через `@RestControllerAdvice`.

## Build & Test Commands
- Сборка: `mvn clean package`
- Все тесты: `mvn test`
- Запуск: `mvn spring-boot:run`

## Testing
- Интеграционные тесты: `@SpringBootTest` + `MockMvc`.
- Имена тестов: `should_<expected>_when_<condition>`.
- Перед завершением задачи: `mvn test` должен быть зелёным.

## Code Standards
- Kotlin Coding Conventions, constructor injection (без field injection).
- DTO отдельно от доменной модели; entity не возвращать из контроллеров.
- Ошибки — через `@ControllerAdvice` с единым форматом `{"error": "..."}`.
- Логирование — SLF4J (`LoggerFactory.getLogger`), не `println`.

## Working Rules
- Каждое изменение сопровождается тестами.
- Не менять существующие тесты предыдущих лаб без явного указания.
- Не коммитить `.env` и секреты. Ключи — из переменных окружения.
- **Не менять `openspec/specs/` и `openspec/archive/` напрямую** — только через `propose → apply → archive`.



# Short Link Service — Kotlin / Spring Boot / Maven

## Project Structure
- `src/main/kotlin/com/example/shortlink/` — основной код
- `src/test/kotlin/com/example/shortlink/` — тесты
- `openspec/` — спеки, изменения, архив (создаётся участником)

## Build & Test Commands
- Сборка: `mvn clean package`
- Тесты: `mvn test` 
- Запуск: `mvn spring-boot:run`

## Code Standards
- Kotlin Coding Conventions, constructor injection (без field injection).
- DTO отдельно от доменной модели; entity не возвращать из контроллеров.
- Ошибки — через `@ControllerAdvice` с единым форматом `{"error": "..."}`.
- Логирование — SLF4J (`LoggerFactory.getLogger`), не `println`.

## Testing
- Интеграционные тесты: `@SpringBootTest` + `MockMvc`.
- Имена тестов: `should_<expected>_when_<condition>`.
- Перед коммитом: `mvn test` должен быть зелёным.

## Maven
- Версии зависимостей — в `pom.xml`, без «плавающих» версий.

## OpenSpec
- Спеки и изменения — в ветке участника, не в `main`.
- `proposal` всегда содержит rollback plan и out of scope.
