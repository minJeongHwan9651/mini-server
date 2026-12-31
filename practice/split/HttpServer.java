import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class HttpServer {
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
            Request request = HttpParser.parse(in);
            if(request == null) return;
            line = request.method() + " " + request.target();
            withBody = !request.method().equals("HEAD");
            response = Router.dispatch(request);
        } catch(HttpException e) {
            response = Response.text(e.status, e.getMessage() + "\n");
        } catch(RuntimeException e) {
            e.printStackTrace();
            response = Response.text(500, "서버 오류\n");
        }
        send(out, response, withBody);
        System.out.printf("%s -> %d (%.1f ms)%n", line, response.status(), (System.nanoTime() - start) / 1e6);
    }

    private static void send(OutputStream out, Response response, boolean withBody) throws IOException{
        StringBuilder head = new StringBuilder();

        head.append(
            "HTTP/1.1 " + response.status() + " " 
            + response.reason() + "\r\n"
        );
        response.headers().forEach(
            (name, value) -> head.append(
                name + ": " + value + "\r\n"
            )
        );
        if(response.status() != 204)
            head.append("Content-Length: " + response.body().length + "\r\n");
        head.append("Date: " + DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now(ZoneOffset.UTC)) + "\r\n");
        head.append("Connection: close\r\n");
        head.append("\r\n");

        out.write(head.toString().getBytes(StandardCharsets.ISO_8859_1));
        if(withBody) out.write(response.body());
    }
}
