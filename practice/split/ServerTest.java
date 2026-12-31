import java.io.*;
import java.nio.charset.StandardCharsets;

public class ServerTest {
    static String ask(String request) throws IOException{
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        HttpServer.handle(new ByteArrayInputStream(request.getBytes(StandardCharsets.UTF_8)), out);
        return out.toString(StandardCharsets.UTF_8);
    }

    static String ask(String method, String path, String body) throws IOException{
        int length = body.getBytes(StandardCharsets.UTF_8).length;
        return ask(method + " " + path + " HTTP/1.1\r\nHost: a\r\nContent-Length: " + length + "\r\n\r\n" + body);
    }

    static void check(String name, String answer, String status, String end){
        boolean ok = answer.startsWith("HTTP/1.1 " + status) && answer.endsWith(end);
        System.err.println((ok? "통과 ": "실패 ") + name + (ok? "": " → " + answer.lines().findFirst().orElse("응답 없음")));
    }

    public static void main(String[] args) throws IOException{
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        Main.routes();

        check("인사", ask("GET", "/hello?name=%EA%B9%80", ""), "200", "hello, 김!\n");
        check("HEAD는 본문 없이", ask("HEAD", "/hello", ""), "200", "\r\n\r\n");
        check("없는 주소", ask("GET", "/nope", ""), "404", "/nope\n");
        check("다른 메서드", ask("POST", "/hello", ""), "405", "POST\n");
        check("잘못된 %", ask("GET", "/hello?name=%zz", ""), "400", "%zz\n");
        check("Host 없음", ask("GET / HTTP/1.1\r\n\r\n"), "400", "없음\n");
        check("너무 긴 줄", ask("GET /" + "a".repeat(10000)), "431", "김\n");
        check("너무 큰 본문", ask("POST /notes HTTP/1.1\r\nHost: a\r\nContent-Length: 9999999\r\n\r\n"), "413", "큼\n");
        check("메모 남기기", ask("POST", "/notes", "text=장보기"), "201", "남겼어요\n");
        check("메모 고치기", ask("PUT", "/notes/1", "text=운동"), "200", "고쳤어요\n");
        check("메모 읽기", ask("GET", "/notes/1", ""), "200", "\r\n\r\n운동\n");
        check("메모 지우기", ask("DELETE", "/notes/1", ""), "204", "\r\n\r\n");
        check("지운 메모", ask("GET", "/notes/1", ""), "404", "1\n");
    }
}
