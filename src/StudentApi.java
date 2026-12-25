import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class StudentApi implements HttpHandler {
    private static final int MAX_BYTES = 32768;
    private final StudentDirectory directory = new StudentDirectory();

    public static HttpServer createServer(int port) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/", new StudentApi());
        return server;
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        HttpServer server = createServer(port);
        server.start();
        System.out.println("Student API: http://127.0.0.1:" + server.getAddress().getPort() + "/api/students");
    }

    record Response(int status, Object body, String location, String allow) {
        static Response ok(Object data) { return new Response(200, data, null, null); }
        static Response created(String path, Object data) { return new Response(201, data, path, null); }
        static Response error(int status, String message) {
            return new Response(status, Map.of("error", message), null, null);
        }
        static Response methods(String allowed) {
            return new Response(405, Map.of("error", "Method not allowed."), null, allowed);
        }
        String json() { return status == 204 ? "" : Json.encode(body); }
    }

    // Transport adapter. The same request handler can be tested without opening a port.
    @Override public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String type = exchange.getRequestHeaders().getFirst("Content-Type");
            byte[] input = exchange.getRequestBody().readNBytes(MAX_BYTES + 1);
            Response response = request(method, path, type, input);
            var headers = exchange.getResponseHeaders();
            headers.set("Cache-Control", "no-store");
            headers.set("X-Content-Type-Options", "nosniff");
            if (response.location() != null) headers.set("Location", response.location());
            if (response.allow() != null) headers.set("Allow", response.allow());
            if (response.status() == 204 || method.equals("HEAD")) {
                exchange.sendResponseHeaders(response.status(), -1);
            } else {
                byte[] body = response.json().getBytes(UTF_8);
                headers.set("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(response.status(), body.length);
                exchange.getResponseBody().write(body);
            }
        }
    }

    Response request(String method, String path, String contentType, byte[] input) {
        if (input.length > MAX_BYTES) return Response.error(413, "Request exceeds 32 KiB.");
        boolean writes = method.equals("POST") || method.equals("PUT");
        if (writes && (contentType == null ||
                !contentType.split(";", 2)[0].strip().equalsIgnoreCase("application/json"))) {
            return Response.error(415, "Send Content-Type: application/json.");
        }
        try {
            String body = UTF_8.newDecoder().decode(ByteBuffer.wrap(input)).toString();
            return route(method, path, body);
        } catch (CharacterCodingException e) {
            return Response.error(400, "Expected UTF-8.");
        } catch (NoSuchElementException e) {
            return Response.error(404, e.getMessage());
        } catch (IllegalStateException e) {
            return Response.error(409, e.getMessage());
        } catch (IllegalArgumentException e) {
            return Response.error(400, e.getMessage());
        }
    }

    private Response route(String method, String path, String body) {
        if (path.equals("/api/mentors")) {
            return method.equals("GET") ? Response.ok(directory.mentors()) : Response.methods("GET");
        }
        if (path.equals("/api/opportunities")) {
            return method.equals("GET") ? Response.ok(directory.opportunities()) : Response.methods("GET");
        }
        if (path.equals("/api/students")) {
            return switch (method) {
                case "GET" -> Response.ok(directory.all());
                case "POST" -> {
                    StudentPortfolio p = directory.save(null, Json.parse(body));
                    yield Response.created(path + "/" + p.getStudent().getStudentId(), directory.describe(p));
                }
                default -> Response.methods("GET, POST");
            };
        }

        String[] parts = path.split("/", -1);
        if (!path.startsWith("/api/students/") || parts.length > 6 || parts[3].isEmpty()) {
            return Response.error(404, "Route not found.");
        }
        String id = parts[3];
        if (parts.length == 4) {
            return switch (method) {
                case "GET" -> Response.ok(directory.describe(directory.find(id)));
                case "PUT" -> Response.ok(directory.describe(directory.save(id, Json.parse(body))));
                case "DELETE" -> {
                    directory.remove(id);
                    yield new Response(204, null, null, null);
                }
                default -> Response.methods("GET, PUT, DELETE");
            };
        }
        if (!parts[4].equals("applications")) return Response.error(404, "Route not found.");
        StudentPortfolio p = directory.find(id);
        if (parts.length == 5) {
            return switch (method) {
                case "GET" -> Response.ok(directory.applications(p));
                case "POST" -> {
                    String code = StudentDirectory.text(Json.parse(body), "code");
                    Application a = directory.apply(p, code);
                    yield Response.created(path + "/" + code, directory.describe(a));
                }
                default -> Response.methods("GET, POST");
            };
        }
        Application a = directory.application(p, parts[5]);
        if (method.equals("GET")) return Response.ok(directory.describe(a));
        if (!method.equals("PUT")) return Response.methods("GET, PUT");
        String status = StudentDirectory.text(Json.parse(body), "status");
        ApplicationStatus next = ApplicationStatus.valueOf(status);
        if (a.getStatus() != next) a.updateStatus(next);
        return Response.ok(directory.describe(a));
    }
}
