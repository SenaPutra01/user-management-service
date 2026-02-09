# USER MANAGEMENT SERVICE

## INTRODUCTION

Backend service ini menangani **autentikasi (JWT + refresh token)** dan **manajemen user**.
Dibangun menggunakan **Spring Boot**, **PostgreSQL**, **Redis**, dan **RabbitMQ** (sebagai event publisher internal).

---

## Architecture & Flow Diagrams

### High-Level Architecture

![User Management & Notification Architecture](images/architecture-user-management.png)

Diagram ini menggambarkan interaksi antara Client, User Management Service, Redis, PostgreSQL, RabbitMQ, dan Notification Service. User Management Service bertindak sebagai **event producer**, sedangkan Notification Service berperan sebagai **event consumer**.

---

### Flow Login (All Users)

![Flow Login](images/flow-login.png)

Alur login mencakup validasi kredensial, pengecekan user di database, verifikasi password terenkripsi, hingga pembuatan JWT yang dikembalikan ke client.

---

### Flow Create User (Admin Only)

![Flow Create User](images/flow-create-user.png)

Proses ini dilindungi oleh JWT dan role-based authorization. Hanya user dengan role **Admin** yang dapat membuat user baru, sekaligus mem-publish event ke RabbitMQ setelah data berhasil disimpan.

---

### Flow Update Password (All Users)

![Flow Update Password](images/flow-update-password.png)

Flow ini memastikan token valid, mencocokkan password lama, lalu melakukan hashing pada password baru sebelum disimpan ke database.

---

## 1. Run the Services

### Requirement

- Java JDK 21
- Maven 3.9+
- PostgreSQL
- Redis
- RabbitMQ
- Docker & Docker Compose (opsional)

Cek instalasi:

```bash
java -version
mvn -v
```

---

### Set Environment Variables

#### Linux / macOS

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=users_db
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
export JWT_SECRET=your_jwt_secret
```

#### Windows (PowerShell)

```powershell
setx DB_HOST "localhost"
setx DB_PORT "5432"
setx DB_NAME "users_db"
setx DB_USERNAME "postgres"
setx DB_PASSWORD "your_password"
setx JWT_SECRET "your_jwt_secret"
```

---

### Menjalankan Tanpa Docker

```bash
cd user-management
mvn clean package
mvn spring-boot:run
```

Atau:

```bash
java -jar target/user-management-*.jar
```

Aplikasi berjalan di:

```
http://localhost:8080
```

---

### Menjalankan Dengan Docker

```bash
docker compose up --build
```

Background:

```bash
docker compose up -d
```

Stop:

```bash
docker compose down
```

---

## 2. Configure Local Setup

### Struktur Folder Project

```text
user-management
├── src
│   ├── main
│   │   ├── java
│   │   │   └── senadev/usermanagement
│   │   │       ├── config
│   │   │       ├── controller
│   │   │       ├── dto
│   │   │       ├── entity
│   │   │       ├── repository
│   │   │       ├── service
│   │   │       ├── util
│   │   │       └── UserManagementApplication.java
│   │   └── resources
│   │       └── application.properties
│   └── test
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

---

### Environment Variables

| Variable          | Deskripsi             |
| ----------------- | --------------------- |
| DB_HOST           | Host PostgreSQL       |
| DB_PORT           | Port PostgreSQL       |
| DB_NAME           | Nama database         |
| DB_USERNAME       | Username DB           |
| DB_PASSWORD       | Password DB           |
| REDIS_HOST        | Host Redis            |
| REDIS_PORT        | Port Redis            |
| RABBITMQ_HOST     | Host RabbitMQ         |
| RABBITMQ_PORT     | Port RabbitMQ         |
| RABBITMQ_USERNAME | Username RabbitMQ     |
| RABBITMQ_PASSWORD | Password RabbitMQ     |
| JWT_SECRET        | Secret JWT            |
| JWT_EXPIRATION_MS | Expired access token  |
| JWT_REFRESH_MS    | Expired refresh token |

---

## 3. Test the Endpoints

### Login

**POST `/auth/login`**

```bash
curl -X POST http://localhost:8080/auth/login \
-H "Content-Type: application/json" \
-d '{
  "userName": "admin",
  "password": "password123"
}'
```

**Response Sukses**

```json
{
  "success": true,
  "message": "Login berhasil",
  "data": {
    "accessToken": "...",
    "refreshToken": "...",
    "accessTokenExpiration": 1710000000000,
    "refreshTokenExpiration": 1710086400000
  },
  "timestamp": 1710000000000
}
```

**Response Gagal (401)**

```json
{
  "success": false,
  "message": "Login gagal: <error_message>",
  "timestamp": 1710000000000
}
```

---

### Refresh Token

**POST `/auth/refresh`**

```bash
curl -X POST http://localhost:8080/auth/refresh \
-H "Content-Type: application/json" \
-d '{
  "userId": "UUID_USER",
  "refreshToken": "REFRESH_TOKEN"
}'
```

---

### Authorization Header

```
Authorization: Bearer <ACCESS_TOKEN>
```

---

### Create User

**POST `/users`**

```bash
curl -X POST http://localhost:8080/users \
-H "Authorization: Bearer <ACCESS_TOKEN>" \
-H "Content-Type: application/json" \
-d '{
  "fullName":"testing",
  "userName":"testing",
  "password":"pass123",
  "email":"testing@gmail.com",
  "roleId": 2
}'
```

**Response Sukses**

```json
{
  "success": true,
  "message": "User berhasil dibuat dengan username: newuser",
  "timestamp": 1710000000000
}
```

**Response Gagal (400)**

```json
{
  "success": false,
  "message": "Input tidak valid: <error>",
  "timestamp": 1710000000000
}
```

**Response Forbidden (403)**

```json
{
  "success": false,
  "message": "Access denied: <error>",
  "timestamp": 1710000000000
}
```

---

### Update Password

**PUT `/users/password`**

```bash
curl -X PUT http://localhost:8080/users/password \
-H "Authorization: Bearer <ACCESS_TOKEN>" \
-H "Content-Type: application/json" \
-d '{
  "oldPassword": "oldpass",
  "newPassword": "newpass"
}'
```

**Response Sukses**

```json
{
  "success": true,
  "message": "Password berhasil diupdate",
  "timestamp": 1710000000000
}
```

**Response Gagal**

```json
{
  "success": false,
  "message": "Gagal update password: <error>",
  "timestamp": 1710000000000
}
```

---

````

---

# HTTP Client File (`user-management.http`)

```http
### Login
POST http://localhost:8080/auth/login
Content-Type: application/json

{
  "userName": "admin",
  "password": "password123"
}

### Refresh Token
POST http://localhost:8080/auth/refresh
Content-Type: application/json

{
  "userId": "UUID_USER",
  "refreshToken": "REFRESH_TOKEN"
}

### Create User
POST http://localhost:8080/users
Authorization: Bearer {{access_token}}
Content-Type: application/json

{
  "fullName":"testing",
  "userName":"testing",
  "password":"pass123",
  "email":"testing@gmail.com",
  "roleId": 2
}

### Update Password
PUT http://localhost:8080/users/password
Authorization: Bearer {{access_token}}
Content-Type: application/json

{
  "oldPassword": "oldpass",
  "newPassword": "newpass"
}
````
