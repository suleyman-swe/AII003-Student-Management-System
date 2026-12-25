# StudentPath HTTP API

Start the server from the project root with `bash run.sh` on macOS or Linux, or `run.bat` in Windows Command Prompt. Open [the student list](http://127.0.0.1:8080/api/students) or use the commands below. The API listens on the local machine. Each restart restores the fictional examples.

## Routes

All paths start with `/api`. Send JSON as UTF-8 with `Content-Type: application/json` for POST and PUT. Maximum body size is 32 KiB.

| Method | Path | Expected result |
| --- | --- | --- |
| GET | `/students` | 200 · All profiles, mentors and applications |
| GET | `/students/{id}` | 200 · One profile |
| POST | `/students` | 201 · New profile with a Location header |
| PUT | `/students/{id}` | 200 · Replaced profile, existing applications kept |
| DELETE | `/students/{id}` | 204 · Student and portfolio removed, empty body |
| GET | `/mentors` | 200 · Mentor names and departments |
| GET | `/opportunities` | 200 · Deadlines, GPA thresholds and visa support |
| GET | `/students/{id}/applications` | 200 · Applications for one student |
| POST | `/students/{id}/applications` | 201 · Submitted application |
| GET | `/students/{id}/applications/{code}` | 200 · One application |
| PUT | `/students/{id}/applications/{code}` | 200 · Updated application status |

## Try the four HTTP methods

Run these commands in another terminal with the server running. Change the port if you used a custom one.

```bash
base=http://127.0.0.1:8080/api
curl -i -X POST "$base/students" -H 'Content-Type: application/json' \
  -d '{"studentId":"ST-500","name":"Ada Lee","gpa":3.5,"skills":["Java"]}'

curl -i "$base/students/ST-500"

curl -i -X PUT "$base/students/ST-500" -H 'Content-Type: application/json' \
  -d '{"studentId":"ST-500","name":"Ada Lee","gpa":3.8,"skills":["Java","SQL"],"mentorName":"Dr. Chen"}'

curl -i -X POST "$base/students/ST-500/applications" -H 'Content-Type: application/json' \
  -d '{"code":"INT-01"}'

curl -i -X PUT "$base/students/ST-500/applications/INT-01" -H 'Content-Type: application/json' \
  -d '{"status":"INTERVIEW"}'

curl -i -X DELETE "$base/students/ST-500"
curl -i "$base/students/ST-500"
```

The last GET returns `404` because the student was deleted.

## Request fields

- `studentId`, `name` and numeric `gpa` are required. IDs accept 1–32 ASCII letters, digits, underscores and dashes. The server stores them in uppercase. GPA must fall between 0 and 4 inclusive.
- `type` defaults to `GENERAL`. For `RESEARCH` include `researchInterest`. For `INTERNSHIP` include the boolean `needsVisaSponsorship`.
- Optional `skills` is a list of strings. Each skill is one value without commas. Optional `mentorName` is a name from `/mentors` or `null`.
- PUT takes the complete editable profile, including the same ID and track. Omitted skills and mentor reset to an empty list and no mentor. Send `mentorName` when writing. The response returns a `mentor` object and the Java-generated `profile` summary.
- Application statuses are `SUBMITTED`, `INTERVIEW`, `OFFER` and `REJECTED`. An interview is optional. Offer and rejection are final. Repeating the current status has no effect.

## Errors

The server returns a JSON object such as `{"error":"GPA must be between 0 and 4."}`. A malformed request or failed eligibility check returns 400. Missing resources return 404, unsupported methods 405, duplicates and illegal transitions 409, oversized bodies 413 and unsupported content types 415.
