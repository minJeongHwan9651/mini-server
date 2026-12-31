import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

record Request(String method, String target, String version, Map<String, String> headers, byte[] body){
    String path(){
        int q = target.indexOf('?');
        return q < 0? target: target.substring(0, q);
    }

    Map<String, String> query() throws HttpException{
        int q = target.indexOf('?');
        return q < 0? Map.of(): parseQuery(target.substring(q + 1));
    }

    Map<String, String> form() throws HttpException{
        return parseQuery(new String(body, StandardCharsets.UTF_8));
    }

    private static Map<String, String> parseQuery(String query) throws HttpException{
        Map<String, String> params = new LinkedHashMap<>();

        for(String pair: query.split("&")){
            if(pair.isEmpty()) continue;
            String[] kv = pair.split("=", 2);
            params.put(decode(kv[0]), kv.length == 2? decode(kv[1]): "");
        }

        return params;
    }
    private static String decode(String s) throws HttpException{
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch(IllegalArgumentException e) {
            throw new HttpException(400, "퍼센트 인코딩이 잘못됨: " + s);
        }
    }
}