package websocket.messages;

// See MasteryLS Phase 6
public class ServerErrorMessage extends ServerMessage {

    private final String message;

    public ServerErrorMessage(String message) {
        super(ServerMessageType.ERROR);
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
