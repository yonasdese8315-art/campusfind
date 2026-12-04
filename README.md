# CampusFind – University Lost and Found Management System

CampusFind is a web-based system that helps students and staff report, search, track, and recover lost items on the university campus.

> **Find it. Report it. Reclaim it.**

## Objectives
- Provide one central platform for reporting lost items.
- Let users report found items.
- Make searching and tracking items simple.
- Improve item recovery and keep secure records.

## Features
**Users:** register and log in, report lost or found items, search and filter, submit ownership claims, track claim status, manage profile.

**Administrators and officers:** manage users and reports, verify and approve or reject claims, record handovers, generate reports, monitor activity.

## Technology Stack

### Frontend
- HTML5
- CSS3
- JavaScript
-vue.js

### Backend
- Java
- Spring Boot
- Spring MVC
- Spring Data JPA

### Database
- Microsoft SQL Server

### Development Tools
- Git
- GitHub
- Maven
- VS Code
- IntelliJ IDEA
- Postman

## System Users

- Students
- Staff Members
- Administrators

## Development Team

- **Frontend:** Vue 3, Vite, HTML5, CSS3, JavaScript
- **Backend:** Java, Spring Boot, Spring MVC, Spring Data JPA
- **Database:** Microsoft SQL Server
- **Tools:** Git, GitHub, Maven, Node.js, IntelliJ IDEA, VS Code, Postman

## Project Structure
```
campusfind/
├── database/    SQL scripts (run 01 → 07)
├── frontend/    Vue + Vite app
├── lib/         SQL Server authentication DLL
├── uploads/     Item photos and claim proofs
├── src/         Spring Boot backend (com.campusfind)
└── pom.xml
```

## Getting Started
1. Run the scripts in `database/` in order (01 to 07) in SSMS.
2. Set your SQL Server details in `src/main/resources/application.properties`.
3. Run `CampusFindApplication` in IntelliJ (backend on port 8080).
4. Start the frontend:
   ```
   cd frontend
   npm install
   npm run dev
   ```
   The app opens at http://localhost:5173

## Status
Under development. Folder structure, database, and basic frontend and backend setup are done. Register, login, items, and claims are in progress.

## Team
| No. | Name | Student ID |
|---|---|---|
| 1 | Yonas Dessie | BDU1602845 |
| 2 | Biruk Endegena | BDU1601150 |
| 3 | Addisu Aschale | BDU1600835 |
| 4 | Amanuel Assefa | BDU1600906 |
| 5 | Eyob Assefa | BDU1601454 |

**Course:** Advanced Programming | **Academic Year:** 2026/2027

## License
MIT License
