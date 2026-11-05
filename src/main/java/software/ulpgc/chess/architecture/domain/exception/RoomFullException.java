package software.ulpgc.chess.architecture.domain.exception;

public class RoomFullException extends RuntimeException{
    public RoomFullException(String message){
        super(message);
    }
}
