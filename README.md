# Hospital Management System (HMS)

A JavaFX-based Hospital Management System structured across domain models, controllers, SQLite storage, and desktop UI views.

---

## 📁 Project Structure

```text
hms/
├── src/
│   └── app/
│       ├── MainApp.java
│       ├── domain/
│       │   ├── Admin.java
│       │   ├── Appointment.java
│       │   ├── AppointmentStatus.java
│       │   ├── Department.java
│       │   ├── DomainException.java
│       │   ├── Employee.java
│       │   ├── MedicalRecord.java
│       │   ├── Patient.java
│       │   ├── Report.java
│       │   ├── Role.java
│       │   └── User.java
│       ├── controllers/
│       │   ├── AdminController.java
│       │   ├── AppointmentController.java
│       │   ├── AuthController.java
│       │   └── MedicalRecordController.java
│       ├── storage/
│       │   ├── AppointmentRepository.java
│       │   ├── DepartmentRepository.java
│       │   ├── MedicalRecordRepository.java
│       │   └── UserRepository.java
│       │   ├── SqliteAppointmentRepository.java
│       │   ├── SqliteDepartmentRepository.java
│       │   ├── SqliteMedicalRecordRepository.java
│       │   ├── SqliteUserRepository.java
│       ├── ui/
│       │   ├── admin/
│       │   │   └── AdminView.java
│       │   ├── appointments/
│       │   │   └── AppointmentsView.java
│       │   ├── login/
│       │   │   └── LoginView.java
│       │   ├── records/
│       │   │   └── RecordsView.java
│       │   └── shell/
│       │       └── MainShellView.java
│       └── tests/
```

---

## Build & Run

### Prerequisites

Make sure you have the following installed:

- Java JDK
- JavaFX SDK
- SQLite JDBC Driver
- Git

### 1. Compile the Application

Compile the application with JavaFX and SQLite JDBC:

```bash
mkdir -p out

javac -Xlint:unchecked \
      -cp "/usr/share/java/sqlite-jdbc.jar" \
      --module-path "/usr/share/openjfx/lib" \
      --add-modules javafx.controls,javafx.fxml,javafx.graphics \
      -d out \
      src/app/MainApp.java \
      $(find src/app/domain src/app/storage src/app/controllers src/app/ui -name "*.java")
```

### 2. Run the Application

Run `MainApp`:

```bash
java --enable-native-access=javafx.graphics \
     -cp "out:/usr/share/java/sqlite-jdbc.jar" \
     --module-path "/usr/share/openjfx/lib" \
     --add-modules javafx.controls,javafx.fxml,javafx.graphics \
     app.MainApp
```

---

## Team Development Workflow

Please follow this workflow for every issue you are assigned.

**Important: Do not push directly to `main`.** All changes must be submitted through feature branches and Pull Requests (PRs).

### 1. Clone the Repository (First Time Only)

```bash
git clone <REPO_URL>
cd hms
```

### 2. Create a New Branch for Your Task

Always make sure your local `main` branch is up to date before creating a feature branch:

```bash
git checkout main
git pull origin main
git checkout -b feature/<task-name>
```

**Example:**

```bash
git checkout -b feature/department-entity
```

### 3. Implement Your Changes

- Place your changes in the appropriate package under `src/app/`:
  - `domain/`
  - `controllers/`
  - `storage/`
  - `ui/`
- Follow all acceptance criteria specified in your GitHub issue.
- Ensure that field mutability (`final`) and validation rules are respected.
- Keep your implementation consistent with the existing project architecture.

### 4. Compile & Verify Locally

Before pushing your code:

- Compile the project.
- Fix any compilation errors or warnings.
- Verify that the application launches as expected.
- Test your changes where applicable.

> **Note:** Make sure your code compiles cleanly before opening a Pull Request.

### 5. Commit & Push Your Branch

Check your changes and push your feature branch:

```bash
git status
git add src/app/
git commit -m "feat: implement <task-description>"
git push -u origin feature/<task-name>
```

### 6. Open a Pull Request (PR)

1. Go to the repository on GitHub.
2. Click **Compare & pull request**.
3. Set the branches:
   - **Base:** `main`
   - **Compare:** `feature/<task-name>`
4. Reference your GitHub issue in the PR description (e.g., `Closes #3`) so it closes automatically upon merging.
5. Wait for code review and approval before merging.

### 7. Sync After Your PR Is Merged

Once your branch is merged into `main`, switch back to `main` and update your local repository:

```bash
git checkout main
git pull origin main
git branch -d feature/<task-name>
```

**If another teammate's PR is merged while you are still working on your branch**, update your branch with:

```bash
git merge main
```
