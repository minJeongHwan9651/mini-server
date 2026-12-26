package server;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

/** 블로킹 에코 서버. c/echo_block.c와 같은 일을 한다: 한 번에 손님 한 명만 상대한다. */
public final class EchoServer {

    static final int DEFAULT_PORT = 8080;
    static final int BACKLOG = 16;

    private EchoServer() {}

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;

        // C의 socket + setsockopt + bind + listen이 생성자 하나에 들어 있다
        try (ServerSocket listenSocket = new ServerSocket(port, BACKLOG)) {
            System.err.println("[Java 블로킹] 대기 중: " + listenSocket.getLocalSocketAddress());
            serve(listenSocket);
        }
    }

    /** 손님을 한 명씩 받아서 끝까지 상대한다. listenSocket이 닫히면 예외로 끝난다. */
    static void serve(ServerSocket listenSocket) throws IOException {
        while (true) {
            Socket conn = listenSocket.accept();          // 손님이 올 때까지 멈춘다
            try (conn) {                                  // 어떻게 끝나든 close()가 불린다
                System.err.println("접속: " + conn.getRemoteSocketAddress());
                echo(conn.getInputStream(), conn.getOutputStream());
                System.err.println("종료: " + conn.getRemoteSocketAddress());
            } catch (IOException e) {
                // 이 손님과의 연결만 끝내고, 서버는 다음 손님을 받는다
                System.err.println("연결 오류: " + e.getMessage());
            }
        }
    }

    /** 받은 바이트를 그대로 돌려준다. 상대가 닫으면(-1) 돌아온다. */
    static void echo(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);                         // C와 달리 n바이트를 다 보낼 때까지 돌아오지 않는다
        }
    }
}
