import java.util.*;

public class Notes {
    private static final Map<Integer, String> NOTES = new TreeMap<>();
    private static int nextId = 1;

    private static String textOf(Request request) throws HttpException{
        String text = request.form().get("text");
        if(text == null || text.isBlank()) throw new HttpException(400, "text가 비어 있음");
        return text;
    }

    private static int existingId(Request request) throws HttpException{
        String last = request.path().substring(request.path().lastIndexOf('/') + 1);
        if(last.matches("[0-9]{1,9}") && NOTES.containsKey(Integer.parseInt(last)))
            return Integer.parseInt(last);
        throw new HttpException(404, "없는 메모: " + last);
    }

    static Response listNotes(Request request){
        StringBuilder list = new StringBuilder();
        NOTES.forEach((id, text) -> list.append(id + ": " + text + "\n"));
        return Response.text(200, list.toString());
    }

    static Response createNote(Request request) throws HttpException{
        int id = nextId;
        NOTES.put(id, textOf(request));
        nextId++;
        Response response = Response.text(201, id + "번 메모를 남겼어요\n");
        response.headers().put("Location", "/notes/" + id);
        return response;
    }

    static Response getNote(Request request) throws HttpException{
        return Response.text(200, NOTES.get(existingId(request)) + "\n");
    }

    static Response putNote(Request request) throws HttpException{
        int id = existingId(request);
        NOTES.put(id, textOf(request));
        return Response.text(200, id + "번 메모를 고쳤어요\n");
    }
    
    static Response deleteNote(Request request) throws HttpException{
        NOTES.remove(existingId(request));
        return Response.empty(204);
    }
}
