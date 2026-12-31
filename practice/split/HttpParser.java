import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class HttpParser {
    static final int MAX_LINE = 8192;
    static final int MAX_HEADERS = 100;
    static final int MAX_BODY = 1024 * 1024;
    static final byte[] NO_BODY = new byte[0];

    static Request parse(InputStream in) throws IOException{
        String line = readLine(in);
        if(line == null) return null;

        String[] parts = parseRequestLine(line);
        Map<String, String> headers = parseHeaders(in);

        if(parts[2].equals("HTTP/1.1") && !headers.containsKey("host"))
            throw new HttpException(400, "Host 헤더가 없음");
        if(headers.containsKey("transfer-encoding"))
            throw new HttpException(501, "Transfer-Encoding은 지원하지 않음");
        return new Request(parts[0], parts[1], parts[2], headers, readBody(in, headers));
    }

    private static byte[] readBody(InputStream in, Map<String, String> headers) throws IOException{
        String value = headers.get("content-length");
        if(value == null) return NO_BODY;
        if(!value.matches("[0-9]{1,18}"))
            throw new HttpException(400, "Content-Length가 숫자가 아님: " + value);
        
        long length = Long.parseLong(value);
        if(length > MAX_BODY) throw new HttpException(413, "본문이 너무 큼");
        if(length == 0) return NO_BODY;

        byte[] body = in.readNBytes((int) length);
        if(body.length < length) throw new HttpException(400, "본문이 끝나기 전에 연결이 끊김");
        return body;
    }

    private static String[] parseRequestLine(String line) throws HttpException{
        String[] parts = line.split(" ", -1);
        if(parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty())
            throw new HttpException(400, "요청 줄이 잘못됨: " + line);
        if(!parts[2].equals("HTTP/1.1") && !parts[2].equals("HTTP/1.0"))
            throw new HttpException(505, "지원하지 않는 버전: " + parts[2]);
        return parts;
    }

    private static Map<String, String> parseHeaders(InputStream in) throws IOException{
        Map<String, String> headers = new LinkedHashMap<>();
        for(int count = 0; ; count++){
            String line = readLine(in);
            if(line == null) throw new HttpException(400, "헤더가 끝나기 전에 연결이 끊김");
            if(line.isEmpty()) return headers;
            if(count == MAX_HEADERS) throw new HttpException(431, "헤더가 너무 많음");
            int colon = line.indexOf(':');
            if(colon <= 0) throw new HttpException(400, "콜론이 없는 헤더: " + line);
            String name = line.substring(0, colon);
            if(name.contains(" ") || name.contains("\t"))
                throw new HttpException(400, "헤더 이름에 공백이 있음: " + line);
            String key = name.toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).strip();
            if(key.equals("host") && headers.containsKey(key))
                throw new HttpException(400, "Host 헤더가 두 개");
            headers.merge(key, value, (a, b) -> a + ", " + b);
        }
    }

    private static String readLine(InputStream in) throws IOException{
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int b;
        while((b = in.read()) != -1){
            if(b == '\n'){
                String s = line.toString(StandardCharsets.ISO_8859_1);
                return s.endsWith("\r") ? s.substring(0, s.length() - 1) : s;
            }
            if(line.size() == MAX_LINE) throw new HttpException(431, "한 줄이 너무 김");
            
            line.write(b);
        }
        if(line.size() > 0) throw new HttpException(400, "줄이 끝나기 전에 연결이 끊김.");
        return null;
    }
}
