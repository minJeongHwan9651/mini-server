import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class Http_04 {
    static final int MAX_LINE = 8192;
    static final int MAX_HEADERS = 100;

    record Request(String method, String target, String version, Map<String, String> headers) {}

    static class HttpException extends IOException{
        final int status;

        HttpException(int status, String message){
            super(message);
            this.status = status;
        }
    }

    public static void main(String[] args) throws IOException{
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
        Request request = parse(in);
        if(request == null) return;
        System.out.println(request);
        respond(out, "hello, " + request.target() + "!!\n");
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