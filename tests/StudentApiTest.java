import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// Run the same cases in memory (default) or over loopback HTTP (--http).
public class StudentApiTest {
    private static final String STUDENTS = "/api/students";
    private static final String ONE = STUDENTS + "/LAB-9";
    private static final String APPS = ONE + "/applications";
    private static final String JSON = "application/json; charset=utf-8";
    private static final String NEW = """
        {"studentId":"lab-9","name":"Çağrı Öztürk","gpa":3.6,"type":"RESEARCH",
         "researchInterest":"Data science","skills":["Java","SQL","java"],"mentorName":"Dr. Chen"}
        """;
    private final StudentApi api = new StudentApi();
    private final String base;
    private final HttpClient client;
    private int cases;

    StudentApiTest(String base) {
        this.base = base;
        client = base == null ? null : HttpClient.newHttpClient();
    }

    private void check(String method, String path, String body, int expected, String contains) throws Exception {
        check(method, path, JSON, body, expected, contains);
    }

    private void check(String method, String path, String type, String body,
                       int expected, String contains) throws Exception {
        int status;
        String result, location, allow;
        if (client == null) {
            var response = api.request(method, path, type, body.getBytes(UTF_8));
            status = response.status();
            result = response.json();
            location = response.location();
            allow = response.allow();
        } else {
            var request = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", type)
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            status = response.statusCode();
            result = response.body();
            location = response.headers().firstValue("Location").orElse(null);
            allow = response.headers().firstValue("Allow").orElse(null);
            if (status != 204 && !response.headers().firstValue("Content-Type").orElse("").contains("application/json")) {
                throw new AssertionError("Expected a JSON response.");
            }
        }
        if (status != expected || !result.contains(contains) || (status == 204 && !result.isEmpty())
                || (status == 201 && (location == null || !location.startsWith(path + "/")))
                || (status == 405 && allow == null)) {
            throw new AssertionError(method + " " + path + " expected " + expected + " / " + contains
                + ", got " + status + " / " + result);
        }
        cases++;
    }

    void run() throws Exception {
        check("GET", STUDENTS, "", 200, "Alex Morgan");
        check("GET", "/api/mentors", "", 200, "Dr. Rivera");
        check("GET", "/api/opportunities", "", 200, "INT-02");
        check("GET", "/api/unknown", "", 404, "error");
        check("PATCH", STUDENTS, "", 405, "error");
        check("GET", ONE, "", 404, "error");
        check("POST", STUDENTS, "text/plain", NEW, 415, "error");
        check("POST", STUDENTS, "x".repeat(32769), 413, "error");
        check("POST", STUDENTS, "{", 400, "error");
        check("POST", STUDENTS, "{\"name\":\"A\",\"name\":\"B\"}", 400, "Duplicate");
        check("POST", STUDENTS, NEW.replace("3.6", "4.1"), 400, "GPA");
        check("POST", STUDENTS, NEW.replace("3.6", "-0.1"), 400, "GPA");
        check("POST", STUDENTS, NEW.replace("3.6", "1e999"), 400, "GPA");
        check("POST", STUDENTS, NEW.replace("lab-9", "bad/id"), 400, "ID");
        check("POST", STUDENTS, NEW.replace("Data science", " "), 400, "researchInterest");
        check("POST", STUDENTS, NEW, 201, "Çağrı Öztürk");
        check("GET", ONE, "", 200, "\"skills\":[\"Java\",\"SQL\"]");
        check("POST", STUDENTS, NEW, 409, "error");
        check("POST", APPS, "{\"code\":\"UNKNOWN\"}", 404, "error");
        check("POST", APPS, "{\"code\":\"INT-05\"}", 400, "Deadline");
        check("POST", APPS, "{\"code\":\"INT-02\"}", 201, "SUBMITTED");
        check("POST", APPS, "{\"code\":\"INT-02\"}", 409, "Duplicate");
        check("GET", APPS, "", 200, "Research Assistant");
        String edited = NEW.replace("Çağrı Öztürk", "Özge \\\"Ada\\\"").replace("3.6", "4.0");
        check("PUT", ONE, edited.replace("Dr. Chen", "Unknown"), 400, "mentor");
        check("GET", ONE, "", 200, "Çağrı Öztürk");
        check("PUT", ONE, edited.replace("lab-9", "abc"), 400, "cannot change");
        check("PUT", ONE, edited.replace("RESEARCH", "GENERAL"), 400, "cannot change");
        check("PUT", ONE, edited, 200, "Özge \\\"Ada\\\"");
        check("GET", ONE, "", 200, "INT-02");
        check("PUT", APPS + "/INT-02", "{\"status\":\"INTERVIEW\"}", 200, "INTERVIEW");
        check("PUT", APPS + "/INT-02", "{\"status\":\"OFFER\"}", 200, "OFFER");
        check("PUT", APPS + "/INT-02", "{\"status\":\"OFFER\"}", 200, "OFFER");
        check("PUT", APPS + "/INT-02", "{\"status\":\"REJECTED\"}", 409, "Invalid");
        check("GET", APPS + "/INT-02", "", 200, "OFFER");
        check("POST", STUDENTS + "/IS-202/applications", "{\"code\":\"INT-02\"}", 400, "Visa");
        check("POST", STUDENTS + "/ST-103/applications", "{\"code\":\"INT-03\"}", 400, "GPA");
        check("DELETE", ONE, "", 204, "");
        check("GET", ONE, "", 404, "error");
        check("DELETE", ONE, "", 404, "error");
        check("POST", STUDENTS, "{\"studentId\":\"A1\",\"name\":\"Ali\",\"gpa\":0}", 201, "GENERAL");
        check("POST", STUDENTS, """
            {"studentId":"A2","name":"Ava","gpa":3,"type":"INTERNSHIP","needsVisaSponsorship":false}
            """, 201, "INTERNSHIP");
        System.out.println("PASS: " + cases + " requests (" + (base == null ? "in memory" : "HTTP") + ")");
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            new StudentApiTest(null).run();
            return;
        }
        if (!args[0].equals("--http")) throw new IllegalArgumentException("Use --http or no argument.");
        HttpServer server = StudentApi.createServer(0);
        server.start();
        try {
            new StudentApiTest("http://127.0.0.1:" + server.getAddress().getPort()).run();
        } finally {
            server.stop(0);
        }
    }
}
