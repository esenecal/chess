package websocket.messages;

// See MasteryLS Phase 6
public class ServerErrorMessage extends ServerMessage {

    private final String errorMessage;

    public ServerErrorMessage(String errorMessage) {
        super(ServerMessageType.ERROR);
        this.errorMessage = errorMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
