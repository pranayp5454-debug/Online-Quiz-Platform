# Quiz-Platform# Java Quiz Platform – Desktop GUI (Swing + JDBC)

A Java-based **desktop quiz platform** for Java programming, built with **Swing** and **JDBC (MySQL)**.

The app supports three roles:

- **Admin** – manages users and views system statistics  
- **Quiz Creator** – creates quizzes and adds questions  
- **Participant** – takes timed quizzes and reviews performance

---

## 🎯 Features

### 👑 Admin

- View all users in a table (ID, name, email, role)
- Add new users (Admin / Creator / Participant)
- Delete users
- View system-wide stats:
  - Total users
  - Number of creators and participants
  - Total quizzes
  - Total attempts
  - Average score across all attempts

### ✍️ Quiz Creator

- Create quizzes with:
  - Title
  - Description
  - Duration (in minutes)
- Add questions to any created quiz:
  - Question text
  - 4 options
  - Select correct answer
- Preview quiz:
  - All questions
  - Options and marked correct answers
- See summary:
  - Total quizzes created
  - Total questions added

### 🧑‍🎓 Participant

- View list of available quizzes
- See quiz details:
  - Title, description, duration, number of questions
- Take **timed quizzes**:
  - Countdown timer
  - Auto-submit on time up
  - Progress indicator: answered / total questions
- View performance:
  - List of previous attempts
  - Score (%) per attempt
  - Best score and average score
  - Attempt details on double-click

---

## 🧱 Tech Stack

- **Language**: Java (Core Java, JDK 24 compatible)
- **GUI**: Swing (JFrame, JPanel, JTable, dialogs)
- **Database**: MySQL
- **Persistence**: JDBC (MySQL Connector/J)
- **Architecture**:
  - `JavaQuizGUI` – main frame, screen routing
  - `DataStore` – JDBC data access layer
  - Model classes: `User`, `Quiz`, `Question`, `Attempt`
  - UI panels: `LoginPanel`, `AdminPanel`, `CreatorPanel`, `ParticipantPanel`
  - `QuizAttemptDialog` – timed quiz window

---

## 🗄️ Database Setup (MySQL)

1. Start your MySQL server.
2. Create the database and tables:

```sql
CREATE DATABASE IF NOT EXISTS quizdb;
USE quizdb;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    role VARCHAR(20) NOT NULL
);

CREATE TABLE IF NOT EXISTS quizzes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    duration_minutes INT NOT NULL,
    creator_id BIGINT,
    FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    text TEXT NOT NULL,
    option1 VARCHAR(255) NOT NULL,
    option2 VARCHAR(255) NOT NULL,
    option3 VARCHAR(255) NOT NULL,
    option4 VARCHAR(255) NOT NULL,
    correct_index INT NOT NULL,
    marks DOUBLE NOT NULL,
    FOREIGN KEY (quiz_id) REFERENCES quizzes(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    participant_id BIGINT NOT NULL,
    quiz_id BIGINT NOT NULL,
    started_at TIMESTAMP,
    finished_at TIMESTAMP,
    score_percentage DOUBLE,
    FOREIGN KEY (participant_id) REFERENCES users(id),
    FOREIGN KEY (quiz_id) REFERENCES quizzes(id)
);
