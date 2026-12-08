# Sana — Smart Clinic Platform

Полноценное медицинское веб-приложение (Java 21 + Spring Boot 3 + PostgreSQL + WebSocket STOMP + OpenPDF/ZXing QR + React/Vite), созданное в стиле Apple Health / Linear.

## Архитектура и ключевые технологии
- **Backend**: Java 21, Spring Boot 3.4, Spring Data JPA, Spring Security (JWT + BCrypt + RBAC: `PATIENT`, `DOCTOR`, `ADMIN` + двухфакторная аутентификация **2FA TOTP / RFC 6238** с QR-кодом и резервными кодами), PostgreSQL 16, WebSocket STOMP (`/ws`), Swagger / OpenAPI (`/swagger-ui.html`), Global Exception Handler (`@RestControllerAdvice`).
- **Паттерны проектирования**:
  - **Layered Architecture**: `controller` → `service` → `repository` → `entity` + `dto` + `mapper`.
  - **Strategy Pattern** (`AiTriageStrategy`): `ExternalLlmStrategy` (при наличии `AI_API_KEY`) и встроенная мультиязычная `ClinicalTriageStrategy` (RU / ҚАЗ / EN) по умолчанию.
  - **Factory + Builder Pattern** (`MedicalDocumentPdfFactory` + `PrescriptionPdfBuilder` / `MedicalCertificatePdfBuilder`): генерация PDF-рецептов и справок на лету с OpenPDF и настоящим QR-кодом ZXing.
- **Клинические и security «вау-фичи»**:
  - **Стартовая медицинская анимация (Splash Screen)**: 60 FPS SVG-линия ЭКГ (`#0D9488`), сходящаяся в объёмный медицинский плюсик с двумя волнами сердцебиения (1 раз за сессию браузера).
  - **Обязательная регистрация с ИИН (РК) и авто-EMR**: 2-шаговая регистрация с автоматическим распознаванием даты рождения и пола по 12-значному ИИН (`YYMMDD` + 7-я цифра), маской телефона `+7 (7__) ___-__-__`, выбором группы крови и аллергий с мгновенным созданием электронной медкарты.
  - **Двухфакторная аутентификация (2FA TOTP / RFC 6238)**: генерация Base32-секрета и QR-кода (Google Authenticator / Apple Пароли / Яндекс Ключ), 6 одноразовых резервных кодов с BCrypt-хэшированием, короткоживущий `tempToken` (`scope=2FA_PENDING`) и удобный 6-ячеечный OTP-ввод в Настройках и при входе.
  - **Говорящий ИИ-помощник «Бэймакс AI» (`BaymaxMascot`)**: векторный мультяшный медицинский персонаж с анимацией движения рта (`baymax-talk`) синхронно с печатью текста по буквам в контекстных подсказках (`RU` / `ҚАЗ` / `EN`) и в шапке чата, анализом симптомов с учётом EMR и записью к врачу в 1 клик.
  - **Allergy Guard** (`409 Conflict`): перекрёстная фармакологическая проверка выписываемого препарата по аллергиям пациента в медкарте.
  - **Защита от двойного бронирования**: `@Transactional` + Optimistic Locking (`@Version`).
  - **PDF + QR-верификация**: публичный эндпоинт `/api/v1/verify/{code}` и страница `/verify/{code}`.
  - **Живая очередь WebSocket STOMP**: мгновенный вызов пациента врачом без перезагрузки страницы.

Подробное описание всех эндпоинтов: [`docs/API_GUIDE.md`](docs/API_GUIDE.md).

## Демо-аккаунты
- **Пациент**: `patient@sana.app` / `Patient123!` (в медкарте аллергия на Пенициллин и Аспирин)
- **Врач**: `doctor@sana.app` / `Doctor123!`
- **Админ**: `admin@sana.app` / `Admin123!`

## Запуск 100% чистого Java 21 Desktop-приложения (без браузера и JS!)
Нативное десктопное приложение на **Java 21 + Swing + FlatLaf + Graphics2D** (открывается в отдельном окне программы как Minecraft, со стартовой ЭКГ-анимацией, ИИН-регистрацией, 2FA, PDF+QR и говорящим Бэймаксом):
```bash
# Сборка JAR
cd backend && mvn -B package -DskipTests

# Запуск нативного Java-приложения (или двойной клик по "Sana Desktop.command" в Finder)
./start-sana-desktop.sh
```

## Локальный веб-запуск (единый сервер на порту 8080)
```bash
cd frontend && npm install && npm run build
rm -rf ../backend/src/main/resources/static && cp -r dist ../backend/src/main/resources/static
cd ../backend && ./mvnw spring-boot:run
```

## Деплой на Render / Railway
Используйте готовые `Dockerfile` и `render.yaml` в корне репозитория (`SPRING_PROFILES_ACTIVE=prod` автоматически парсит `DATABASE_URL`).
