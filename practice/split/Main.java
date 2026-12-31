import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class Main {
    public static void main(String[] args) throws IOException{
        routes();
        ServerSocket listenSocket = new ServerSocket(8080);
        HttpServer.serve(listenSocket);
    }

    static void routes(){
        Router.route("GET", "/", Main::home);
        Router.route("GET", "/health", request -> Response.text(200, "OK\n"));
        Router.route("GET", "/hello", Main::hello);
        Router.route("POST", "/echo", request -> Response.text(200, new String(request.body(), StandardCharsets.UTF_8)));
        Router.route("GET", "/notes", Notes::listNotes);
        Router.route("POST", "/notes", Notes::createNote);
        Router.route("GET", "/notes/{id}", Notes::getNote);
        Router.route("PUT", "/notes/{id}", Notes::putNote);
        Router.route("DELETE", "/notes/{id}", Notes::deleteNote);
    }

    static Response home(Request request){
        return Response.text(200, "mini-server에 오신 걸 환영해요\n/hello\n/health\n");
    }

    static Response hello(Request request) throws HttpException{
        String name = request.query().getOrDefault("name", "Guest");
        return Response.text(200, "hello, " + name + "!\n");
    }
}


// curl -v http://localhost:8080/hello