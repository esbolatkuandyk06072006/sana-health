# Sana Smart Clinic — API Guide

Полное руководство по REST API и WebSocket STOMP медицинской платформы **Sana**.
Интерактивная документация Swagger UI доступна по адресу: `http://localhost:8080/swagger-ui.html`.

Базовый URL: `/api/v1`

---

## 1. Аутентификация и двухфакторная защита (JWT + 2FA TOTP RFC 6238)

Все защищённые эндпоинты требуют заголовок:
```http
Authorization: Bearer <accessToken>
```

> Временный токен `tempToken` со скоупом `2FA_PENDING` (срок жизни 5 минут) принимается **только** на `POST /api/v1/auth/verify-2fa` и блокируется для всех остальных API-эндпоинтов.

### 1.1 Регистрация и вход

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Регистрация пациента по 12-значному ИИН РК (автопарсинг даты рождения и пола) + автоматическое создание электронной медкарты (группа крови, аллергии, хронические заболевания, экстренный контакт) и выдача JWT |
| `POST` | `/api/v1/auth/login` | Public | Вход по `email` и `password`. Если 2FA отключена — выдаёт `accessToken`. Если 2FA включена — возвращает `{ requiresTwoFactor: true, tempToken }` |
| `POST` | `/api/v1/auth/verify-2fa` | Public (`tempToken`) | Завершение входа с 2FA: принимает `{ tempToken, code }` (6-значный TOTP-код или одноразовый резервный код `XXXX-XXXX`) и выдаёт полноценный `accessToken` |
| `GET` | `/api/v1/auth/me` | Authenticated | Профиль текущего пользователя (включая `iin`, `birthDate`, `gender`, `twoFactorEnabled`) |
| `PUT` | `/api/v1/auth/profile` | Authenticated | Обновление ФИО, телефона и языка (`ru` / `kk` / `en`) |
| `POST` | `/api/v1/auth/change-password` | Authenticated | Смена пароля |

#### Пример запроса `POST /api/v1/auth/register` (с ИИН и авто-созданием EMR):
```json
{
  "iin": "030514551234",
  "fullName": "Нурлан Сериков",
  "phone": "+7 (707) 555-44-33",
  "email": "nurlan@sana.app",
  "password": "Patient123!",
  "bloodType": "A+",
  "allergies": ["Пенициллин", "Пыльца"],
  "chronicConditions": "Сезонный ринит",
  "emergencyContact": "Мама • +7 (701) 111-22-33"
}
```

### 1.2 Управление 2FA (TOTP / RFC 6238)

Поддерживаются Google Authenticator, Apple Пароли, Яндекс Ключ и любые стандартные TOTP-приложения (HMAC-SHA1, шаг 30 секунд, допуск ±1 интервал).

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `GET` | `/api/v1/auth/2fa/status` | Authenticated | Статус 2FA: `{ enabled: boolean, remainingBackupCodes: number }` |
| `POST` | `/api/v1/auth/2fa/setup` | Authenticated | Генерация 160-битного Base32-секрета и QR-кода (Base64 PNG) по URI `otpauth://totp/Sana:{email}?secret={secret}&issuer=Sana`. Возвращает `{ qrCodeBase64, manualKey, otpauthUri }` (2FA не активируется до подтверждения) |
| `POST` | `/api/v1/auth/2fa/enable` | Authenticated | Принимает `{ code }` (6-значный TOTP), включает 2FA и возвращает 6 одноразовых резервных кодов (`XXXX-XXXX`), сохраняя в БД их BCrypt-хэши |
| `POST` | `/api/v1/auth/2fa/disable` | Authenticated | Принимает `{ password, code }` (достаточно пароля или действующего кода), отключает 2FA и очищает секрет и резервные коды |

#### Пример ответа `POST /api/v1/auth/login` при включённой 2FA:
```json
{
  "accessToken": null,
  "tokenType": null,
  "expiresInMs": 0,
  "user": null,
  "requiresTwoFactor": true,
  "tempToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

#### Пример завершения входа `POST /api/v1/auth/verify-2fa`:
```json
{
  "tempToken": "eyJhbGciOiJIUzI1NiJ9...",
  "code": "482913"
}
```

---

## 2. Врачи и запись на приём

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `GET` | `/api/v1/doctors` | Public | Список врачей с фильтрацией и ближайшим свободным слотом |
| `GET` | `/api/v1/doctors/{id}/slots` | Public | Свободные слоты врача на дату |
| `GET` | `/api/v1/appointments/my` | Authenticated | Записи текущего пациента или врача |
| `POST` | `/api/v1/appointments` | Authenticated | Создание записи с защитой от двойного бронирования (`@Transactional` + `@Version`) |
| `POST` | `/api/v1/appointments/{id}/check-in` | Authenticated | Постановка в живую очередь с выдачей талона |
| `POST` | `/api/v1/appointments/{id}/call` | `DOCTOR` / `ADMIN` | Приглашение пациента в кабинет (WebSocket STOMP событие) |
| `PATCH` | `/api/v1/appointments/{id}/status` | `DOCTOR` / `ADMIN` | Обновление статуса приёма и врачебных заметок |
| `POST` | `/api/v1/appointments/{id}/cancel` | Authenticated | Отмена записи |

---

## 3. Электронная медкарта (EMR), Allergy Guard и PDF с QR

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `GET` | `/api/v1/emr/me` | Authenticated | Электронная медкарта пациента: группа крови, аллергии, анализы |
| `POST` | `/api/v1/prescriptions` | `DOCTOR` / `ADMIN` | Выписка рецепта или справки. При конфликте с аллергией пациента возвращает `409 Conflict` (`ALLERGY_CONFLICT`) |
| `GET` | `/api/v1/prescriptions/my` | Authenticated | Рецепты и справки текущего пользователя |
| `GET` | `/api/v1/prescriptions/{id}/pdf` | Authenticated | Скачивание PDF-документа с QR-кодом верификации |
| `GET` | `/api/v1/verify/{code}` | Public | Публичная проверка подлинности рецепта/справки по QR-коду |

---

## 4. Sana AI и Живая очередь (WebSocket STOMP)

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `POST` | `/api/v1/ai/chat` | Authenticated | ИИ-триаж симптомов с учётом EMR, аллергий и подбором врачей |
| `GET` | `/api/v1/queue/live` | Public | Текущее табло живой очереди |
| `GET` | `/api/v1/queue/notifications` | Authenticated | Уведомления текущего пользователя |
| `GET` | `/api/v1/admin/stats` | `ADMIN` | Статистика клиники и аналитика |
| `WS` | `/ws` | Public | STOMP WebSocket (`/topic/queue`, `/topic/notifications/{userId}`) |
