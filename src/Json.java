import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// Minimal JSON for the lab. Requests are flat objects with optional string lists.
final class Json {
    private static final Pattern NUMBER = Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");
    private static final String ESCAPES = "\"\\/\b\f\n\r\t";
    private static final String CODES = "\"\\/bfnrt";
    private final String input;
    private int index;

    private Json(String input) { this.input = input; }

    static String encode(Object value) {
        if (value == null) return "null";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?,?> map) {
            return map.entrySet().stream()
                .map(e -> encode(e.getKey().toString()) + ":" + encode(e.getValue()))
                .collect(Collectors.joining(",", "{", "}"));
        }
        if (value instanceof List<?> list) {
            return list.stream().map(Json::encode).collect(Collectors.joining(",", "[", "]"));
        }
        var out = new StringBuilder("\"");
        for (char c : value.toString().toCharArray()) {
            int key = ESCAPES.indexOf(c);
            if (key >= 0 && c != '/') out.append('\\').append(CODES.charAt(key));
            else if (c < 32) out.append(String.format("\\u%04x", (int)c));
            else out.append(c);
        }
        return out.append('"').toString();
    }

    static Map<String,Object> parse(String input) {
        Json parser = new Json(input);
        var fields = new LinkedHashMap<String,Object>();
        parser.require('{');
        if (!parser.take('}')) {
            do {
                String key = parser.string();
                parser.require(':');
                if (fields.containsKey(key)) throw new IllegalArgumentException("Duplicate JSON field.");
                fields.put(key, parser.value());
            } while (parser.take(','));
            parser.require('}');
        }
        parser.whitespace();
        if (parser.index != input.length()) throw parser.invalid();
        return fields;
    }

    private Object value() {
        whitespace();
        if (input.startsWith("\"", index)) return string();
        if (input.startsWith("true", index)) { index += 4; return true; }
        if (input.startsWith("false", index)) { index += 5; return false; }
        if (input.startsWith("null", index)) { index += 4; return null; }
        if (take('[')) {
            var items = new ArrayList<String>();
            if (!take(']')) {
                do { items.add(string()); } while (take(','));
                require(']');
            }
            return items;
        }
        var number = NUMBER.matcher(input).region(index, input.length());
        if (!number.lookingAt()) throw invalid();
        index = number.end();
        return Double.valueOf(number.group());
    }

    private String string() {
        require('"');
        var text = new StringBuilder();
        while (index < input.length()) {
            char c = input.charAt(index++);
            if (c == '"') {
                if (text.codePoints().anyMatch(p -> p >= 0xd800 && p <= 0xdfff)) throw invalid();
                return text.toString();
            }
            if (c < 32) throw invalid();
            if (c == '\\') {
                if (index == input.length()) throw invalid();
                char escape = input.charAt(index++);
                if (escape == 'u') {
                    if (index + 4 > input.length()) throw invalid();
                    String hex = input.substring(index, index + 4);
                    if (!hex.matches("[a-fA-F0-9]{4}")) throw invalid();
                    c = (char) Integer.parseInt(hex, 16);
                    index += 4;
                } else {
                    int key = CODES.indexOf(escape);
                    if (key < 0) throw invalid();
                    c = ESCAPES.charAt(key);
                }
            }
            text.append(c);
        }
        throw invalid();
    }

    private void whitespace() {
        while (index < input.length() && " \n\r\t".indexOf(input.charAt(index)) >= 0) index++;
    }

    private boolean take(char expected) {
        whitespace();
        if (index == input.length() || input.charAt(index) != expected) return false;
        index++;
        return true;
    }

    private void require(char expected) {
        if (!take(expected)) throw invalid();
    }

    private IllegalArgumentException invalid() {
        return new IllegalArgumentException("Expected a JSON object with simple fields or a list of skills.");
    }
}
