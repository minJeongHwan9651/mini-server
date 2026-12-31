import java.nio.charset.StandardCharsets;
import java.util.*;

record Response(int status, Map<String, String> headers, byte[] body){
    static final Map<Integer, String> REASONS = Map.ofEntries(
        Map.entry(200, "OK"), Map.entry(201, "Created"), Map.entry(204, "No Content"),
        Map.entry(400, "Bad Request"), Map.entry(404, "Not Found"), Map.entry(405, "Method Not Allowed"),
        Map.entry(413, "Content Too Large"), Map.entry(431, "Request Header Fields Too Large"),
        Map.entry(500, "Internal Server Error"), Map.entry(501, "Not Implemented"),
        Map.entry(505, "HTTP Version Not Supported")
    );

    String reason(){
        return REASONS.get(status);
    }

    static Response text(int status, String text){
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", "text/plain; charset=utf-8");
        return new Response(status, headers, text.getBytes(StandardCharsets.UTF_8));
    }

    static Response empty(int status){
        return new Response(status, new LinkedHashMap<>(), new byte[0]);
    }
}