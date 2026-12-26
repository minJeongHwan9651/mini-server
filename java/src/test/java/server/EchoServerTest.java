package server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EchoServerTest {

    private ServerSocket listenSocket;

    @BeforeEach
    void startServer() throws IOException {
        listenSocket = new ServerSocket(0);               // 0번: 비어 있는 포트를 커널이 골라 준다
        Thread server = new Thread(() -> {
            try {
                EchoServer.serve(listenSocket);
            } catch (IOException expected) {
                // 테스트가 끝나 listenSocket을 닫으면 여기로 온다
            }
        });
        server.setDaemon(true);
        server.start();
    }

    @AfterEach
    void stopServer() throws IOException {
        listenSocket.close();
    }

    private Socket connect() throws IOException {
        Socket s = new Socket(InetAddress.getLoopbackAddress(), listenSocket.getLocalPort());
        s.setSoTimeout(3000);                             // 응답이 없으면 테스트가 멈추지 않고 실패하게
        return s;
    }

    @Test
    void echoesBytesLargerThanBuffer() throws IOException {
        byte[] data = new byte[5000];                     // 버퍼(1024)보다 크게
        for (int i = 0; i < data.length; i++) data[i] = (byte) i;
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        EchoServer.echo(new ByteArrayInputStream(data), out);

        assertArrayEquals(data, out.toByteArray());
    }

    @Test
    void echoesOverSocket() throws IOException {
        try (Socket s = connect()) {
            byte[] msg = "안녕 hello\n".getBytes(StandardCharsets.UTF_8);
            s.getOutputStream().write(msg);
            assertArrayEquals(msg, s.getInputStream().readNBytes(msg.length));
        }
    }

    @Test
    void servesNextClientAfterFirstLeaves() throws IOException {
        for (int i = 0; i < 3; i++) {
            try (Socket s = connect()) {
                s.getOutputStream().write('A' + i);
                assertEquals('A' + i, s.getInputStream().read());
            }
        }
    }
}
