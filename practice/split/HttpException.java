import java.io.IOException;

public class HttpException extends IOException{
    final int status;

    HttpException(int status, String message){
        super(message);
        this.status = status;
    }
}