package websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import org.jetbrains.annotations.NotNull;
import websocket.commands.UserGameCommand;

/**
 * Handles the opening, communication, and closing of a websocket connection. See the WebSocketHandler in PetShop,
 * and MasteryLS "WebSocket".
 */
public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        ctx.enableAutomaticPings();
        System.out.println("WebSocket Connected");
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        // The server receives a message from the client, which would be JSON message in the format of UserGameCommand
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        // Check the command type. Depending on the command, call a specific command.
        switch (command.getCommandType()) {
            case CONNECT:
                ctx.send("\"CONNECT\"");
                break;
            case MAKE_MOVE:
                ctx.send("\"MAKE_MOVE\"");
                break;
            case LEAVE:
                ctx.send("\"LEAVE\"");
                break;
            case RESIGN:
                ctx.send("\"RESIGN\"");
                break;
            default:
                break;
        }
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        System.out.println("WebSocket Closed");
    }
}
