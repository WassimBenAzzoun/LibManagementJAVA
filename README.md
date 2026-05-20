# Library Management System

Spring Boot MVC library management system with:

- Spring Security session-based authentication
- Role-based access control for admin, librarian, and member users
- PostgreSQL with Hibernate-managed schema updates
- Spring Data JPA repositories
- Thymeleaf server-rendered UI
- Docker Compose for the full application stack

## Prerequisites

- Docker Desktop

## Run the full stack with Docker Compose

```powershell
docker compose up --build
```

Then open:

- `http://localhost:8080/login`

To stop everything:

```powershell
docker compose down
```

To also remove the PostgreSQL and uploaded-cover volumes:

```powershell
docker compose down -v
```

## Run locally without app container

If you prefer to run Spring Boot on your machine and only keep PostgreSQL in Docker, you still can.

Requirements:

- Java 21
- Docker Desktop

If Maven picks up a different JDK on Windows, point `JAVA_HOME` to your Java 21 install before running the wrapper:

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
```

Start only PostgreSQL:

```powershell
docker compose up -d postgres
```

Then run the application:

```powershell
.\mvnw.cmd spring-boot:run
```

## Default bootstrap admin

- Email: `admin@library.local`
- Password: `Admin123!`

Override with environment variables if needed:

- `APP_BOOTSTRAP_ADMIN_NAME`
- `APP_BOOTSTRAP_ADMIN_EMAIL`
- `APP_BOOTSTRAP_ADMIN_PASSWORD`

## Main routes

- `/login`
- `/register`
- `/catalog`
- `/member/loans`
- `/librarian/dashboard`
- `/admin/dashboard`
