# Sana — Smart Clinic Platform

Полноценное медицинское веб-приложение (Java 21 + Spring Boot 3 + PostgreSQL + WebSocket STOMP + OpenPDF/ZXing QR + React/Vite), созданное в стиле Apple Health / Linear.

## Архитектура и ключевые технологии
- **Backend**: Java 21, Spring Boot 3.4, Spring Data JPA, Spring Security (JWT + BCrypt + RBAC: `PATIENT`, `DOCTOR`, `ADMIN` + двухфакторная аутентификация **2FA TOTP / RFC 6238** с QR-кодом и резервными кодами), PostgreSQL 16, WebSocket STOMP (`/ws`), Swagger / OpenAPI (`/swagger-ui.html`), Global Exception Handler (`@RestControllerAdvice`).
- **Паттерны проектирования**:
  - **Layered Architecture**: `controller` → `service` → `repository` → `entity` + `dto` + `mapper`.
  - **Strategy Pattern** (`AiTriageStrategy`): `ExternalLlmStrategy` (при наличии `AI_API_KEY`) и встроенная мультиязычная `ClinicalTriageStrategy` (RU / ҚАЗ / EN) по умолчанию.
  - **Factory + Builder Pattern** (`MedicalDocumentPdfFactory` + `PrescriptionPdfBuilder` / `MedicalCertificatePdfBuilder`): генерация PDF-рецептов и справок на лету с OpenPDF и настоящим QR-кодом ZXing.
- **Клинические и security «вау-фичи»**:
  - **Двухфакторная аутентификация (2FA TOTP / RFC 6238)**: генерация Base32-секрета и QR-кода (Google Authenticator / Apple Пароли / Яндекс Ключ), 6 одноразовых резервных кодов с BCrypt-хэшированием, короткоживущий `tempToken` (`scope=2FA_PENDING`) и удобный 6-ячеечный OTP-ввод в Настройках и при входе.
  - **Allergy Guard** (`409 Conflict`): перекрёстная фармакологическая проверка выписываемого препарата по аллергиям пациента в медкарте.
  - **Защита от двойного бронирования**: `@Transactional` + Optimistic Locking (`@Version`).
  - **PDF + QR-верификация**: публичный эндпоинт `/api/v1/verify/{code}` и страница `/verify/{code}`.
  - **Живая очередь WebSocket STOMP**: мгновенный вызов пациента врачом без перезагрузки страницы.
  - **Sana AI + SanaMascot**: анализ симптомов с учётом EMR, оценка срочности, подбор реальных врачей из БД с записью в 1 клик и анимированный маскот-помощник с контекстными подсказками.

Подробное описание всех эндпоинтов: [`docs/API_GUIDE.md`](docs/API_GUIDE.md).

## Демо-аккаунты
- **Пациент**: `patient@sana.app` / `Patient123!` (в медкарте аллергия на Пенициллин и Аспирин)
- **Врач**: `doctor@sana.app` / `Doctor123!`
- **Админ**: `admin@sana.app` / `Admin123!`

## Локальный запуск (единый сервер на порту 8080)
```bash
cd frontend && npm install && npm run build
rm -rf ../backend/src/main/resources/static && cp -r dist ../backend/src/main/resources/static
cd ../backend && ./mvnw spring-boot:run
```

## Деплой на Render / Railway
Используйте готовые `Dockerfile` и `render.yaml` в корне репозитория (`SPRING_PROFILES_ACTIVE=prod` автоматически парсит `DATABASE_URL`).
