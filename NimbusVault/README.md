# NimbusVault – Cloud-Based File Storage and Sharing Platform

NimbusVault is a secure cloud-based file storage and sharing application built using Java and Spring Boot. It allows users to upload, download, organize, manage, and securely share files.

The application provides JWT-based authentication, Google OAuth login, role-based access control, file sharing, public links, activity tracking, and administrative management.

## Features

### Authentication and Security
- User registration and login
- JWT access and refresh tokens
- Google OAuth authentication
- Email verification
- OTP-based password reset
- Role-based authorization (USER / ADMIN)
- Rate limiting

### File Management
- Upload and download files
- File rename and delete
- File search and pagination
- Storage quota management
- MinIO object storage

### Folder Management
- Create and organize folders
- Nested folders
- Move files between folders
- Folder rename and deletion

### Trash Management
- Soft delete and restore files
- Permanent file deletion
- Automatic cleanup of files older than 30 days

### File Sharing
- Share files with other registered users
- VIEW and DOWNLOAD permissions
- Public sharing links with expiration
- Revoke sharing permissions
- Email notifications

### Admin and Dashboard
- User management
- Enable and disable accounts
- Change user storage quotas
- Activity logs
- Dashboard statistics
- Request ID tracking

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4.1.2 | Backend framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database operations |
| PostgreSQL 16 | Relational database |
| Flyway | Database migrations |
| MinIO | Object storage |
| JWT | Authentication |
| Google OAuth | Google login |
| Docker | Containerization |
| Docker Compose | Multi-container orchestration |
| Swagger / OpenAPI | API documentation |
| Postman | API testing |
| JUnit 5 and Mockito | Unit testing |
| Testcontainers | Integration testing |
| Maven | Build management |

## System Architecture

```text
              Client
                |
                v
        Spring Boot REST API
                |
       +--------+--------+
       |        |        |
       v        v        v
   Security  Services  Controllers
       |        |
       |   +----+------+
       |   |           |
       v   v           v
    JWT  PostgreSQL   MinIO
         Database   File Storage
                       |
                    MailHog
```

## Project Structure

```text
NimbusVault/
|
+-- src/
|   +-- main/
|   |   +-- java/com/mathan/nimbusvault/
|   |   |   +-- config/
|   |   |   +-- controller/
|   |   |   +-- dto/
|   |   |   +-- entity/
|   |   |   +-- repository/
|   |   |   +-- security/
|   |   |   +-- service/
|   |   +-- resources/
|   |       +-- db/migration/
|   |       +-- application.yaml
|   |
|   +-- test/
|
+-- Dockerfile
+-- docker-compose.yml
+-- pom.xml
+-- README.md
```

## Getting Started

### Prerequisites

- Java 21
- Docker Desktop
- Git

### 1. Clone the repository

```bash
git clone https://github.com/dev-mathan/Java-Projects.git
```

Open the NimbusVault project directory.

### 2. Configure environment variables

Create a `.env` file in the project root.

Configure the following variables:

```properties
POSTGRES_USER=your_database_username
POSTGRES_PASSWORD=your_database_password
MINIO_ROOT_USER=your_minio_username
MINIO_ROOT_PASSWORD=your_minio_password
PGADMIN_PASSWORD=your_pgadmin_password
JWT_SECRET=your_secure_jwt_secret
GOOGLE_CLIENT_ID=your_google_client_id
```

Never commit your `.env` file or expose actual secrets.

### 3. Build the Docker image

```bash
docker build -t nimbusvault:1.0 .
```

### 4. Start the application

```bash
docker compose up -d
```

### 5. Check running containers

```bash
docker compose ps
```

### 6. View application logs

```bash
docker compose logs app --tail=100
```

## Application URLs

| Service | URL |
|---|---|
| NimbusVault API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| PostgreSQL | localhost:5432 |
| MinIO Console | http://localhost:9001 |
| pgAdmin | http://localhost:5050 |
| MailHog | http://localhost:8025 |

## Main API Endpoints

| Module | Endpoint | Method |
|---|---|---|
| Authentication | `/api/v1/auth/register` | POST |
| Authentication | `/api/v1/auth/login` | POST |
| Authentication | `/api/v1/auth/refresh` | POST |
| User | `/api/v1/users/me` | GET |
| Files | `/api/v1/files` | GET / POST |
| Files | `/api/v1/files/{fileId}/download` | GET |
| Files | `/api/v1/files/{fileId}` | GET / DELETE |
| Folders | `/api/v1/folders` | GET / POST |
| File Sharing | `/api/v1/shares` | POST |
| Dashboard | `/api/v1/dashboard/stats` | GET |
| Admin | `/api/v1/admin/users` | GET |
| Activity Logs | `/api/v1/admin/activity-logs` | GET |

For the complete endpoint list and request examples, visit Swagger UI.

## Testing

### Run all tests

```bash
./mvnw clean verify
```

On Windows PowerShell:

```powershell
.\mvnw.cmd "-DargLine=-Duser.timezone=UTC" clean verify
```

The project includes:
- Mockito-based service unit tests
- PostgreSQL Testcontainers integration tests
- MinIO-compatible storage integration tests

## Docker Commands

Stop containers:

```bash
docker compose down
```

Stop containers and preserve database and storage volumes:

```bash
docker compose down
```

Rebuild and restart the application:

```bash
docker compose up -d --build
```

View container status:

```bash
docker compose ps
```

## Security

- JWT-based authentication
- Role-based access control
- Password hashing
- Email verification
- File ownership validation
- Share permission validation
- Expiring public links
- Environment-based secret configuration

## Author

**Mathan Ravi**

MCA Graduate | Java Full Stack Developer

GitHub: https://github.com/dev-mathan

## License

This project is licensed under the MIT License.