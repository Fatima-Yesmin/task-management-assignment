# Task Management System (JWT + JPA)

### 1. Setup Instructions
1. Import the `database_final.sql` file into your MySQL Server.
2. Update `src/main/resources/application.properties` with your MySQL username and password.
3. Run `mvn spring-boot:run` or start the application from your IDE.
4. Use the provided Postman collection to test endpoints.

### 2. Architecture Explanation
- **Backend:** Spring Boot (Java)
- **Security:** Spring Security with JWT (Stateless Authentication).
- **Data Layer:** Spring Data JPA with Hibernate.
- **Database:** MySQL.
- **Key Features:** Role-Based Access Control (RBAC) for ADMIN and USER, Audit logging (CreatedBy/UpdatedAt), and Soft Delete for tasks.