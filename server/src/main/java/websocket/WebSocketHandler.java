package websocket;

import io.javalin.websocket.*;
import org.jetbrains.annotations.NotNull;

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
        ctx.send(ctx.message());
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        System.out.println("WebSocket Closed");
    }
}
