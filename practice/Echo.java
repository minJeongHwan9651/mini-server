import java.io.*;
import java.net.*;

public class Echo {
    public static void main(String[] args) throws IOException{
        ServerSocket listenSocket = new ServerSocket(8080);
        serve(listenSocket);
    }

    static void serve(ServerSocket listenSocket) throws IOException{
        while(true){
            Socket conn = listenSocket.accept();
            try{
                InputStream in = conn.getInputStream();          
                OutputStream out = conn.getOutputStream();
                echo(in, out);
            } catch(IOException e) {
                System.err.println("연결 오류: " + e.getMessage());
            } finally {
                conn.close();
            }
        }
    }

    static void echo(InputStream in, OutputStream out) throws IOException{
        byte[] buf = new byte[1024];
        int n;
        while((n = in.read(buf)) != -1){
            out.write(buf, 0, n);
        }
    }
}
