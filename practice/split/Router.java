import java.io.IOException;
import java.util.*;

public class Router {
    private static final Map<String, Map<String, Handler>> ROUTES = new HashMap<>();

    static void route(String method, String path, Handler handler){
        ROUTES.computeIfAbsent(path, p -> new TreeMap<>()).put(method, handler);
    }

    static Response dispatch(Request request) throws IOException{
        String path = request.path();
        Map<String, Handler> methods = ROUTES.get(path);
        if(methods == null && path.contains("/"))
            methods = ROUTES.get(path.substring(0, path.lastIndexOf('/')) + "/{id}");
        
        if(methods == null)
            return Response.text(404, "없는 주소: " + request.target() + "\n");
        
        String method = request.method().equals("HEAD")? "GET": request.method();
        Handler handler = methods.get(method);
        if(handler == null){
            Response response = Response.text(405, "허용하지 않는 메서드: " + request.method() + "\n");
            response.headers().put("Allow", String.join(", ", methods.keySet()));
            return response;
        }
        return handler.handle(request);
    }
}
