# StudentPath

**AII003 · Software Engineering Principles**  
Student research and internship portfolios in Java 17.

The original Student class diagram models profiles, mentors and applications. A Java HTTP API exposes the same objects to a browser interface. The project needs a JDK and a modern browser. There are no package installs, build tools or external services.

## Run StudentPath

From the project root, use `bash run.sh` on macOS or Linux, or `run.bat` in Windows Command Prompt. Keep the terminal running and open [http://127.0.0.1:8080/](http://127.0.0.1:8080/). The Java server serves both the interface and the API. Opening the HTML file directly will skip the server. Use `Ctrl+C` to stop the server. Pass a port such as `bash run.sh 9090` if 8080 is busy.

A full JDK 17 or newer is required. To compile and run manually, use the following commands.

```bash
javac --release 17 -encoding UTF-8 -d out src/*.java tests/*.java
java -cp out StudentApp
```

The API runs locally with fictional data in memory. Changes survive a browser refresh and are cleared on restart.

## Student interface · 21 December 2026

1. Search by student ID or name. Filter the directory by General, Research or Internship.
2. Click **Add student**. For example, enter Ada Lee, ST-500 and a GPA of 3.50. Choose Research, enter a research interest and assign a mentor.
3. Open **Edit profile**, add two skills separated by a comma and save. The ID and track stay fixed so the profile keeps its application history.
4. Choose **Add application**. Select Software Engineering Intern and submit. Change its status to Interview in the applications list.
5. Open **Opportunities** to compare deadlines, minimum GPA and visa support. Select Taylor Reed and try Research Assistant to see the original visa rule in action.
6. Use **View API** to inspect the JSON. Return to Students, select ST-500 and use the trash icon to test deletion. You can cancel before the record is removed.

On a small screen, select a student to see the profile and use **All students** to return to the list.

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

- `src/StudentApp.java` serves the interface and starts the API on one local port.
- `web/index.html`, `web/styles.css` and `web/app.js` contain the accessible forms, responsive layout and fetch calls.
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
