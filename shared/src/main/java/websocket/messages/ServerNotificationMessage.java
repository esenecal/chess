package websocket.messages;

// See MasteryLS Phase 6
public class ServerNotificationMessage extends ServerMessage {

    private final String message;

    public ServerNotificationMessage(String message) {
        super(ServerMessageType.NOTIFICATION);
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
