import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

// The web client and API share one origin. Only the public web files are served.
public class StudentApp {
    private static final Map<String,String> FILES = Map.of(
        "index.html", "text/html; charset=utf-8",
        "styles.css", "text/css; charset=utf-8",
        "app.js", "text/javascript; charset=utf-8",
        "campus.svg", "image/svg+xml",
        "cap.svg", "image/svg+xml");

    static String fileFor(String path) {
        if (path.equals("/")) return "index.html";
        if (path.startsWith("/") && FILES.containsKey(path.substring(1))) return path.substring(1);
        return null;
    }

    static void serve(HttpExchange exchange) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            var headers = exchange.getResponseHeaders();
            if (!method.equals("GET") && !method.equals("HEAD")) {
                headers.set("Allow", "GET, HEAD");
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            String file = fileFor(exchange.getRequestURI().getPath());
            if (file == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] content = Files.readAllBytes(Path.of("web", file));
            headers.set("Content-Type", FILES.get(file));
            headers.set("Cache-Control", "no-store");
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'; base-uri 'none'");
            if (method.equals("HEAD")) {
                headers.set("Content-Length", String.valueOf(content.length));
                exchange.sendResponseHeaders(200, -1);
            } else {
                exchange.sendResponseHeaders(200, content.length);
                exchange.getResponseBody().write(content);
            }
        }
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        if (!Files.isRegularFile(Path.of("web", "index.html"))) {
            throw new IOException("Run StudentApp from the project root, next to the web directory.");
        }
        HttpServer server = StudentApi.createServer(port);
        server.createContext("/", StudentApp::serve);
        server.start();
        System.out.println("StudentPath: http://127.0.0.1:" + server.getAddress().getPort() + "/");
        System.out.println("Press Ctrl+C to stop. Changes are kept in memory until the server stops.");
    }
}
