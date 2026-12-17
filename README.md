Client Portal and Project Management System

A web-based Client Portal and Project Management System developed using Java Spring Boot, Spring Security, Hibernate, Thymeleaf, and MySQL.

The application helps businesses manage client relationships and project workflows through a centralized platform. Administrators can manage projects, assign tasks, track milestones, share documents, generate invoices, and communicate project updates with clients.

Features

1. Authentication and Security

- Secure login functionality.
- Role-based access for administrators and clients.
- Protected application pages using Spring Security.

2. Dashboard

- Overview of project information.
- Project status and progress tracking.
- Centralized access to project management modules.

3. Project Management

- Create, view, edit, and delete projects.
- Manage project descriptions, budgets, dates, and priorities.
- Track project statuses.
- Associate projects with clients.

4. Task Management

- Create and manage project tasks.
- Assign tasks and track their progress.
- Update task statuses.

5. Milestone Management

- Create and manage project milestones.
- Set milestone dates.
- Track milestone completion and status.
- Link milestones to their respective projects.

6. Document Management

- Upload and manage project documents.
- Associate documents with projects.
- Support document sharing between administrators and clients.

7. Invoice Management

- Create and manage invoices.
- Maintain invoice items.
- View invoice details and payment information.

8. Collaboration and Project Tracking

- Project activity tracking.
- Project comments and discussions.
- Client project approvals.

Technology Stack

Component| Technology
Programming Language| Java
Backend Framework| Spring Boot
Security| Spring Security
ORM| Hibernate / Spring Data JPA
Database| MySQL
Frontend| HTML, CSS, JavaScript
Template Engine| Thymeleaf
Build Tool| Maven
Development Environment| Visual Studio Code

Database Design

The application uses MySQL to store and manage project-related information.

Main database tables include:

- "users" – User accounts and roles.
- "clients" – Client information.
- "projects" – Project details and status.
- "tasks" – Project task information.
- "milestones" – Project milestones.
- "documents" – Project document records.
- "invoices" – Invoice information.
- "invoice_items" – Individual invoice items.
- "project_activities" – Project activity records.
- "project_comments" – Project discussions.
- "project_approvals" – Client approval records.

Application Workflow

1. The administrator logs in to the application.
2. The administrator manages client and project information.
3. Projects are created and associated with clients.
4. Tasks and milestones are created to organize project work.
5. Documents are uploaded and shared.
6. Project activities and comments help track communication.
7. Clients can review project information and provide approvals.
8. Invoices are generated and managed through the platform.

Installation and Setup

Prerequisites

Install the following before running the application:

- Java Development Kit (JDK 21)
- MySQL Server
- MySQL Workbench (optional)
- Git
- Visual Studio Code (or another Java IDE)

1. Clone the Repository

git clone https://github.com/Anitha-1318/client-portal.git

2. Open the Project

Open the cloned "client-portal" folder containing "pom.xml" in Visual Studio Code.

3. Create the MySQL Database

Open MySQL Workbench and execute:

CREATE DATABASE client_portal_db;

4. Configure Database Properties

Copy "application-example.properties" to a new file named "application.properties" inside:

"src/main/resources/"

Update the database username and password in "application.properties" according to your local MySQL configuration.

Important: Do not upload your actual "application.properties" file or database credentials to GitHub.

5. Run the Application

Open the terminal in the project root folder and execute:

Windows:

.\mvnw.cmd spring-boot:run

Linux / macOS:

./mvnw spring-boot:run

6. Access the Application

Open your browser and visit:

http://localhost:8080

Project Structure

client-portal/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/clientportal/client_portal/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── entity/
│   │   │       ├── repository/
│   │   │       └── service/
│   │   │
│   │   └── resources/
│   │       ├── templates/
│   │       ├── application-example.properties
│   │       └── application.properties
│   │
│   └── test/
│
├── .mvn/
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md

Future Enhancements

- Advanced project timeline and Gantt chart visualization.
- Payment gateway integration.
- Automated invoice reminders.
- Enhanced reporting and analytics.
- Extended REST API support.

Author

Anitha S

GitHub: https://github.com/Anitha-1318

License

This project is developed as part of a Java Full-Stack Internship project.