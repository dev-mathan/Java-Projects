# JWT Authentication with Spring Boot

A learning project that shows stateless authentication in a REST API using Spring Security and JSON Web Tokens (JWT). Users sign up, log in to receive a token, and use that token to call protected endpoints.

## Features

- User signup with BCrypt password hashing
- Login with email and password, returning a signed JWT
- A custom filter that validates the token on each request
- Stateless sessions
- MySQL persistence with Spring Data JPA

## Tech Stack

| Technology | Version |
|---|---|
| Java | 17 |
| Spring Boot | 4.1.1 |
| Spring Security | Managed by Spring Boot |
| Spring Data JPA | Managed by Spring Boot |
| JJWT | 0.12.6 |
| MySQL | Local server |
| Lombok | Managed by Spring Boot |
| Maven | Wrapper included |

## Project Structure

```text
src/main/java/com/example/jwt_learning/
├── config/SecuriyConfig.java            # Security rules and password encoder
├── controller/
│   ├── UserController.java              # Signup and login
│   └── TestController.java              # Protected test endpoint
├── Dto/LoginRequest.java
├── entity/User.java
├── repository/UserRepository.java
├── service/
│   ├── UserService.java                 # Registration and login logic
│   ├── JwtService.java                  # Creates and reads tokens
│   ├── JwtAuthenticationFilter.java     # Checks the Bearer token
│   └── CustomUserDetailsService.java    # Loads users by email
└── JwtLearningApplication.java
```

## How It Works

1. The client signs up. The password is hashed with BCrypt and stored.
2. The client logs in. If the password matches, the server returns a JWT valid for 1 hour.
3. The client sends the token in the `Authorization: Bearer <token>` header.
4. `JwtAuthenticationFilter` verifies the token, loads the user and authenticates the request.

## Getting Started

### Prerequisites

- JDK 17 or later
- MySQL running on `localhost:3306`

### 1. Clone the repository

```bash
git clone https://github.com/dev-mathan/Java-Projects.git
cd Java-Projects/Jwt-Auth-SpringBoot
```

### 2. Set the database credentials

The database `jwt_learning_db` is created automatically. The username defaults to `root` and the password defaults to empty.

macOS or Linux:

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_password
```

Windows PowerShell:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password"
```

### 3. Run the application

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The API starts at `http://localhost:8080`.

## API Endpoints

| Method | Endpoint | Auth required | Description |
|---|---|---|---|
| POST | `/api/auth/signup` | No | Register a user |
| POST | `/api/auth/login` | No | Log in and get a token |
| GET | `/api/test` | Yes | Check that the token works |

### Sign up

```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"name":"Test User","email":"test@example.com","password":"secret123"}'
```

Returns `201 Created` with the saved user.

### Log in

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"secret123"}'
```

Returns the JWT as plain text.

### Call the protected endpoint

```bash
curl http://localhost:8080/api/test \
  -H "Authorization: Bearer <your_token>"
```

Response:

```text
JWT authentication successful!
```

Without a valid token, the request is rejected.

## Known Limitations

- The signing key is generated at startup, so all tokens stop working after a restart.
- The signup response includes the password hash.
- Duplicate email addresses are not blocked.
- There is no input validation or custom error handling.
- There are no refresh tokens or roles.

## Planned Improvements

- Load the signing key from an environment variable
- Return a response DTO without the password
- Reject duplicate emails and validate input
- Return clear `401` responses for failed logins
- Add refresh tokens, role-based access and tests

## Author

**Mathan Ravi**

GitHub: [dev-mathan](https://github.com/dev-mathan)