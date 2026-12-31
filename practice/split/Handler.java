import java.io.IOException;

interface Handler{
    Response handle(Request request) throws IOException;
}
