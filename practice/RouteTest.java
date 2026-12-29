import java.io.*;
import java.nio.charset.StandardCharsets;

public class RouteTest {
    static String ask(String request) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Http_05.handle(new ByteArrayInputStream(request.getBytes(StandardCharsets.ISO_8859_1)), out);
        return out.toString(StandardCharsets.UTF_8);
    }

    static String get(String target) throws IOException {
        return ask("GET " + target + " HTTP/1.1\r\nHost: a\r\n\r\n");
    }

    static void check(String name, boolean ok) {
        System.out.println((ok ? "통과  " : "실패  ") + name);
    }

    public static void main(String[] args) throws IOException {
        Http_05.routes();
        PrintStream screen = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));   // 접근 로그는 잠시 끈다
        System.setErr(new PrintStream(OutputStream.nullOutputStream()));
        String ok = get("/hello"), name = get("/hello?name=%EA%B9%80"), amp = get("/hello?name=Q%26A&x=1");
        String none = get("/favicon.ico"), bug = get("/bug"), bad = get("/hello?name=%zz");
        String post = ask("POST /hello HTTP/1.1\r\nHost: a\r\n\r\n");
        String head = ask("HEAD /hello HTTP/1.1\r\nHost: a\r\n\r\n");
        String noHost = ask("GET /hello HTTP/1.1\r\n\r\n");
        System.setOut(screen);

        check("200", ok.startsWith("HTTP/1.1 200 OK\r\n") && ok.endsWith("\r\n\r\nhello, Guest!\n"));
        check("한글 이름", name.endsWith("hello, 김!\n"));
        check("값 안의 &", amp.endsWith("hello, Q&A!\n"));
        check("없는 주소는 404", none.startsWith("HTTP/1.1 404 "));
        check("다른 메서드는 405와 Allow", post.startsWith("HTTP/1.1 405 ") && post.contains("Allow: GET\r\n"));
        check("HEAD는 본문 없이 길이만", head.contains("Content-Length: 14\r\n") && head.endsWith("\r\n\r\n"));
        check("잘못된 %는 400", bad.startsWith("HTTP/1.1 400 "));
        check("Host 없으면 400 응답", noHost.startsWith("HTTP/1.1 400 "));
        // check("버그는 500, 이유는 숨긴다", bug.startsWith("HTTP/1.1 500 ") && !bug.contains("여덟"));
    }
}