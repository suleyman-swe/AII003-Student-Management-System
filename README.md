# StudentPath

**AII003 · Software Engineering Principles**  
Student research and internship portfolios in Java 17.

The original Student class diagram models profiles, mentors and applications. This version exposes the same objects through an HTTP API. It uses the standard JDK and requires no additional libraries.

## Run the API

From the project root, use `bash run.sh` on macOS or Linux, or `run.bat` in Windows Command Prompt. Open [http://127.0.0.1:8080/api/students](http://127.0.0.1:8080/api/students). Use `Ctrl+C` to stop the server. Pass a port such as `bash run.sh 9090` if 8080 is busy.

A full JDK 17 or newer is required. To compile and run manually, use the following commands.

```bash
javac --release 17 -encoding UTF-8 -d out src/*.java tests/*.java
java -cp out StudentApi
```

The API runs locally with fictional data in memory. Changes survive a browser refresh and are cleared on restart.

## HTTP methods · 16 December 2026

| Operation | Request | Success |
| --- | --- | --- |
| List or find students | `GET /api/students` or `GET /api/students/RS-101` | 200 |
| Create a student | `POST /api/students` | 201 |
| Edit a profile | `PUT /api/students/RS-101` | 200 |
| Remove a student | `DELETE /api/students/RS-101` | 204 |

The [API guide](docs/API.md) includes a complete curl walkthrough, request fields, response codes and application routes.

## Student class diagram

![StudentPath UML class diagram](docs/class-diagram.svg)

[Editable Graphviz source](docs/class-diagram.dot)

| Design | Implementation |
| --- | --- |
| Encapsulation | `Student` validates names and GPA and provides a read-only view of skills. |
| Inheritance and polymorphism | `ResearchStudent` and `InternshipStudent` override `getProfile()`. |
| Composition | `StudentPortfolio` creates and owns a student's applications. |
| Aggregation | A portfolio can reference one independent `Mentor`. |
| Association | Each `Application` refers to one `Opportunity` and one `Student`. |
| Rules | `StudentPortfolio.apply()` checks deadline, minimum GPA, visa support and duplicate applications. |
| Status | `Application.updateStatus()` enforces the allowed transitions below. |

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED
    SUBMITTED --> INTERVIEW
    SUBMITTED --> OFFER
    SUBMITTED --> REJECTED
    INTERVIEW --> OFFER
    INTERVIEW --> REJECTED
```

## Code and tests

- `src/Main.java` runs the original console demonstration.
- `src/StudentApi.java` maps HTTP methods and paths to Java operations.
- `src/StudentDirectory.java` maintains portfolios and returns fields for each response.
- `src/Json.java` reads the flat request format and writes JSON responses.
- `tests/StudentApiTest.java` checks valid requests, invalid fields, application rules and response codes.

| Task | macOS / Linux | Windows Command Prompt |
| --- | --- | --- |
| Console demo | `bash run.sh demo` | `run.bat demo` |
| Test in memory | `bash run.sh test` | `run.bat test` |
| Test through HTTP | `bash run.sh test --http` | `run.bat test --http` |

The HTTP test starts a separate server on a free local port and stops it when done. It has its own student records.
