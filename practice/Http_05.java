import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class Http_05 {
    static final int MAX_LINE = 8192;
    static final int MAX_HEADERS = 100;

    record Request(String method, String target, String version, Map<String, String> headers){
        String path(){
            int q = target.indexOf('?');
            return q < 0? target: target.substring(0, q);
        }

        Map<String, String> query() throws HttpException{
            int q = target.indexOf('?');
            return q < 0? Map.of(): parseQuery(target.substring(q + 1));
        }
    }

    static Map<String, String> parseQuery(String query) throws HttpException{
        Map<String, String> params = new LinkedHashMap<>();

        for(String pair: query.split("&")){
            if(pair.isEmpty()) continue;
            String[] kv = pair.split("=", 2);
            params.put(decode(kv[0]), kv.length == 2? decode(kv[1]): "");
        }

        return params;
    }

    static String decode(String s) throws HttpException{
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch(IllegalArgumentException e) {
            throw new HttpException(400, "퍼센트 인코딩이 잘못됨: " + s);
        }
    }

    static final Map<Integer, String> REASONS = Map.of(
        200, "OK", 400, "Bad Request", 404, "Not Found", 405, "Method Not Allowed",
        431, "Request Header Fields Too Large", 500, "Internal Server Error",
        501, "Not Implemented", 505, "HTTP Version Not Supported"
    );

    record Response(int status, Map<String, String> headers, byte[] body){
        static Response text(int status, String text){
            Map<String, String> headers = new LinkedHashMap<>();
            headers.put("Content-Type", "text/plain; charset=utf-8");
            return new Response(status, headers, text.getBytes(StandardCharsets.UTF_8));
        }
    }

    interface Handler{
        Response handle(Request request) throws IOException;
    }

    static final Map<String, Map<String, Handler>> ROUTES = new HashMap<>();

    static void route(String method, String path, Handler handler){
        ROUTES.computeIfAbsent(path, p -> new TreeMap<>()).put(method, handler);
    }

    static void routes(){
        route("GET", "/", Http_05::home);
        route("GET", "/health", request -> Response.text(200, "OK\n"));
        route("GET", "/hello", Http_05::hello);
        // route("GET", "/bug", request -> Response.text(200, "" + Integer.parseInt("여덟")));
    }

    static Response home(Request request){
        return Response.text(200, "mini-server에 오신 걸 환영해요\n/hello\n/health\n");
    }

    static Response hello(Request request) throws HttpException{
        String name = request.query().getOrDefault("name", "Guest");
        return Response.text(200, "hello, " + name + "!\n");
    }

    static Response dispatch(Request request) throws IOException{
        Map<String, Handler> methods = ROUTES.get(request.path());
        if(methods == null)
            return Response.text(404, "없는 주소: " + request.target() + "\n");
        
        String method = request.method().equals("HEAD")? "GET": request.method();
        Handler handler = methods.get(method);
        if(handler == null){
            Response response = Response.text(405, "허용하지 않는 메서드: " + request.method() + "\n");
            response.headers().put("Allow", String.join(", ", methods.keySet()));
            return response;
        }
        return handler.handle(request);
    }

    static class HttpException extends IOException{
        final int status;

        HttpException(int status, String message){
            super(message);
            this.status = status;
        }
    }

    public static void main(String[] args) throws IOException{
        routes();
        ServerSocket listenSocket = new ServerSocket(8080);
        serve(listenSocket);
    }

    static void serve(ServerSocket listenSocket) throws IOException{
        while(true){
            Socket conn = listenSocket.accept();
            try(conn){
                handle(new BufferedInputStream(conn.getInputStream()), conn.getOutputStream());
            } catch(HttpException e){
                System.err.println(e.status + " " + e.getMessage());
            } catch(IOException e){
                System.err.println("연결 오류: " + e.getMessage());
            }
        }
    }

    static void handle(InputStream in, OutputStream out) throws IOException{
        long start = System.nanoTime();
        String line = "-";
        boolean withBody = true;

        Response response;
        try {
            Request request = parse(in);
            if(request == null) return;
            line = request.method() + " " + request.target();
            withBody = !request.method().equals("HEAD");
            response = dispatch(request);
        } catch(HttpException e) {
            response = Response.text(e.status, e.getMessage() + "\n");
        } catch(RuntimeException e) {
            e.printStackTrace();
            response = Response.text(500, "서버 오류\n");
        }
        send(out, response, withBody);
        System.out.printf("%s -> %d (%.1f ms)%n", line, response.status(), (System.nanoTime() - start) / 1e6);
    }

    static void send(OutputStream out, Response response, boolean withBody) throws IOException{
        StringBuilder head = new StringBuilder();

        head.append(
            "HTTP/1.1 " + response.status() + " " 
            + REASONS.get(response.status()) + "\r\n"
        );
        response.headers.forEach(
            (name, value) -> head.append(
                name + ": " + value + "\r\n"
            )
        );
        head.append("Content-Length: " + response.body().length + "\r\n");
        head.append("Date: " + DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now(ZoneOffset.UTC)) + "\r\n");
        head.append("Connection: close\r\n");
        head.append("\r\n");

        out.write(head.toString().getBytes(StandardCharsets.ISO_8859_1));
        if(withBody) out.write(response.body());
    }

    static void respond(OutputStream out, String text) throws IOException{
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        String head = "HTTP/1.1 200 OK\r\n"
            + "Content-Type: text/plain; charset=utf-8\r\n"
            + "Content-Length: " + body.length + "\r\n"
            + "Connection: close\r\n"
            + "\r\n";
        out.write(head.getBytes(StandardCharsets.ISO_8859_1));
        out.write(body);
    }

    static Request parse(InputStream in) throws IOException{
        String line = readLine(in);
        if(line == null) return null;

        String[] parts = parseRequestLine(line);
        Map<String, String> headers = parseHeaders(in);

        if(parts[2].equals("HTTP/1.1") && !headers.containsKey("host"))
            throw new HttpException(400, "Host 헤더가 없음");
        if(headers.containsKey("transfer-encoding"))
            throw new HttpException(501, "Transfer-Encoding은 지원하지 않음");
        return new Request(parts[0], parts[1], parts[2], headers);
    }

    static String[] parseRequestLine(String line) throws HttpException{
        String[] parts = line.split(" ", -1);
        if(parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty())
            throw new HttpException(400, "요청 줄이 잘못됨: " + line);
        if(!parts[2].equals("HTTP/1.1") && !parts[2].equals("HTTP/1.0"))
            throw new HttpException(505, "지원하지 않는 버전: " + parts[2]);
        return parts;
    }

    static Map<String, String> parseHeaders(InputStream in) throws IOException{
        Map<String, String> headers = new LinkedHashMap<>();
        for(int count = 0; ; count++){
            String line = readLine(in);
            if(line == null) throw new HttpException(400, "헤더가 끝나기 전에 연결이 끊김");
            if(line.isEmpty()) return headers;
            if(count == MAX_HEADERS) throw new HttpException(431, "헤더가 너무 많음");
            int colon = line.indexOf(':');
            if(colon <= 0) throw new HttpException(400, "콜론이 없는 헤더: " + line);
            String name = line.substring(0, colon);
            if(name.contains(" ") || name.contains("\t"))
                throw new HttpException(400, "헤더 이름에 공백이 있음: " + line);
            String key = name.toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).strip();
            if(key.equals("host") && headers.containsKey(key))
                throw new HttpException(400, "Host 헤더가 두 개");
            headers.merge(key, value, (a, b) -> a + ", " + b);
        }
    }

    static String readLine(InputStream in) throws IOException{
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int b;
        while((b = in.read()) != -1){
            if(b == '\n'){
                String s = line.toString(StandardCharsets.ISO_8859_1);
                return s.endsWith("\r") ? s.substring(0, s.length() - 1) : s;
            }
            if(line.size() == MAX_LINE) throw new HttpException(431, "한 줄이 너무 김");
            
            line.write(b);
        }
        if(line.size() > 0) throw new HttpException(400, "줄이 끝나기 전에 연결이 끊김.");
        return null;
    }
}


// curl -v http://localhost:8080/hello