package server;

import dataaccess.*;
import dataaccess.sql.SqlAuthDAO;
import dataaccess.sql.SqlGameDAO;
import dataaccess.sql.SqlUserDAO;
import io.javalin.*;
import io.javalin.http.Context;
import com.google.gson.Gson;
import io.javalin.websocket.WsConfig;
import requestresult.*;
import service.*;
import websocket.WebSocketHandler;

import java.net.http.WebSocket;
import java.util.Map;

public class Server {

    private final Javalin javalin;

    // declaration of the userDAO. can be changed easily to switch the specific backend implementation.
    // This must be declared here; otherwise, it will not persist.
    // Got this idea from the CS 240 Discord.
    UserDAO userDAO;
    AuthDAO authDAO;
    GameDAO gameDAO;
    WebSocketHandler wsHandler;

    public Server() {

        try {
            this.userDAO = new SqlUserDAO();
            this.authDAO = new SqlAuthDAO();
            this.gameDAO = new SqlGameDAO();
        } catch (DataAccessException ex) {
            System.out.println(ex.getMessage());
        }

        this.wsHandler = new WebSocketHandler(authDAO, gameDAO);

        javalin = Javalin.create(config -> config.staticFiles.add("web"))
                .delete("/db", this::clearDB)
                .post("/user", this::registerUser)
                .post("/session", this::loginUser)
                .delete("/session", this::logoutUser)
                .get("/game", this::listGames)
                .post("/game", this::createGame)
                .put("/game", this::joinGame)
                .ws("/ws", this::websocket);

        // Register your endpoints and exception handlers here.

    }

    /**
     * According to the type of websocket action, call the method within the WebSocketHandler that fulfills the action.
     */
    private void websocket(WsConfig wsConfig) {
        // The wsHandler is essentially a 3-in-one object that fits the requirements for each.
        // See PetShop PetServer.
        wsConfig.onConnect(wsHandler);
        wsConfig.onMessage(wsHandler);
        wsConfig.onClose(wsHandler);
    }

    // https://masteryls.com/course/7b46ce1a-2b79-4455-b706-aea79f1b51ac/topic/def865eb-0fc9-4383-a2a2-05bb46528ab1
    // used as reference in implementing endpoints, method reference for lambda, etc.

    // HANDLERS **********************************************************************

    /**
     * Clear database; remove all users, games, authTokens
     *
     * @param context context data for HTTP request
     */
    private void clearDB(Context context) {

        Gson serializer = new Gson();

        StorageService storageService = new StorageService(userDAO, authDAO, gameDAO);

        try {
            storageService.clear();
            context.status(200);
            context.contentType("application/json");
        } catch (Exception ex) {
            context.status(500);
            var message = Map.of("message", ex.getMessage());
            context.json(serializer.toJson(message));
        }

    }

    /**
     * Register new user. Handler.
     *
     * @param context context data for HTTP request
     */
    private void registerUser(Context context) {
        // We get a username and password from context.

        // Deserialize JSON into registerRequest object. UserData.class denotes how to repopulate.
        // masteryls.com/course/7b46ce1a-2b79-4455-b706-aea79f1b51ac/topic/38ed2906-754f-4b0e-a59a-274a422bffcf, and the WEB
        // API one.
        Gson serializer = new Gson();

        RegisterRequest request = serializer.fromJson(context.body(), RegisterRequest.class);

        // ensure all the proper components of the request exist. If not, it is a bad request. Also
        // ensure they are not empty.
        if (request.username() == null || request.password() == null || request.email() == null ||
                request.username().isEmpty() || request.password().isEmpty() || request.email().isEmpty()) {
            context.status(400);
            var message = Map.of("message", "Error: bad request");
            context.json(serializer.toJson(message));
            return;
        }

        // make a register service call.
        try {
            // pass in userDAO.
            RegisterResult result = new UserService(userDAO, authDAO).register(request);

            // Serialize result to JSON and send it back
            String jsonData = serializer.toJson(result);
            context.status(200);
            context.json(jsonData);

        } catch (AlreadyTakenException ex) {
            // send back the error message
            context.status(403);
            // see MasteryLS, "JSON and Serialization"
            var message = Map.of("message", ex.getMessage());
            context.json(serializer.toJson(message));
        } catch (Exception ex) {
            // General exceptions, including other DataAccessExceptions and AuthCollisionException.
            context.status(500);
            context.json(serializer.toJson(Map.of("message", "Error: " + ex.getMessage())));
        }
    }

    /**
     * Log in existing user by creating a new authToken
     *
     * @param context context data for HTTP request
     */
    private void loginUser(Context context) {
        Gson serializer = new Gson();

        // Deserialize username and password into LoginRequest.
        LoginRequest request = serializer.fromJson(context.body(), LoginRequest.class);

        // ensure we have a good request.
        if (request.username() == null || request.password() == null ||
                request.username().isEmpty() || request.password().isEmpty()) {

            // see Web API on MasterLS.
            context.status(400);
            var message = Map.of("message", "Error: bad request");
            context.json(serializer.toJson(message));
            return;
        }

        // Make the request to UserService
        try {
            LoginResult result = new UserService(userDAO, authDAO).login(request);
            // serialize the result and send it to the front end.
            context.status(200);
            context.json(serializer.toJson(result));
        } catch (UnauthorizedCredentialsException ex) {
            context.status(401);
            var message = Map.of("message", ex.getMessage());
            context.json(serializer.toJson(message));
        } catch (Exception ex) {
            context.status(500);
            context.json(serializer.toJson(Map.of("message", "Error: " + ex.getMessage())));
        }
    }

    /**
     * Logout user that is logged in
     *
     * @param context context data for HTTP request
     */
    private void logoutUser(Context context) {
        Gson serializer = new Gson();

        // Serialize header authToken to logout request.
        // https://javalin.io/documentation#context, Web API MasteryLS HTTP Headers
        LogoutRequest request = new LogoutRequest(context.header("authorization"));

        try {
            // make logout request.
            UserService userService = new UserService(userDAO, authDAO);
            userService.logout(request);
            context.status(200);
            context.contentType("application/json");
        } catch (NonexistentAuthException ex) {

            // authToken did not exist, nothing removed.
            context.status(401);
            var message = Map.of("message", ex.getMessage());
            context.json(serializer.toJson(message));

        } catch (Exception ex) {
            // other exceptions.
            context.status(500);
            context.json(serializer.toJson(Map.of("message", "Error: " + ex.getMessage())));
        }

    }

    /**
     * Get list of all games
     *
     * @param context data for HTTP request
     */
    private void listGames(Context context) {

        Gson serializer = new Gson();

        // get authToken and build request
        ListGamesRequest request = new ListGamesRequest(context.header("authorization"));

        try {
            ListGamesResult result = new GameService(authDAO, gameDAO).listGames(request);
            // serialize result.
            var message = Map.of("games", result.gameList());
            context.status(200);
            context.json(serializer.toJson(message));
        } catch (NonexistentAuthException ex) {
            context.status(401);
            context.json(serializer.toJson(Map.of("message", ex.getMessage())));
        } catch (Exception ex) {
            context.status(500);
            context.json(serializer.toJson(Map.of("message", "Error: " + ex.getMessage())));
        }
    }

    /**
     * Create a new game
     *
     * @param context data for HTTP request
     */
    private void createGame(Context context) {
        // get auth token, name.
        Gson serializer = new Gson();
        String authToken = context.header("authorization");
        CreateGameRequest request = serializer.fromJson(context.body(), CreateGameRequest.class);
        // To add the authToken, initialize another request and replace the old one.
        request = new CreateGameRequest(authToken, request.gameName());

        // ensure we have a good request. Taken and modified from loginUser.
        if (request.authToken() == null || request.gameName() == null ||
                request.authToken().isEmpty() || request.gameName().isEmpty()) {

            // see Web API on MasterLS.
            context.status(400);
            context.json(serializer.toJson(Map.of("message", "Error: bad request")));
            return;
        }

        // Run the service call.
        try {

            CreateGameResult result = new GameService(authDAO, gameDAO).createGame(request);

            context.status(200);
            context.json(serializer.toJson(result));

        } catch (NonexistentAuthException ex) {
            context.status(401);
            context.json(serializer.toJson(Map.of("message", ex.getMessage())));
        } catch (Exception ex) {
            context.status(500);
            context.json(serializer.toJson(Map.of("message", "Error: " + ex.getMessage())));
        }
    }

    /**
     * Verify that a game exists, adds caller as requested color to game
     *
     * @param context data for HTTP request
     */
    private void joinGame(Context context) {
        // get auth token, name. See createGame
        Gson serializer = new Gson();
        String authToken = context.header("authorization");
        JoinGameRequest request = serializer.fromJson(context.body(), JoinGameRequest.class);
        // To add the authToken, initialize another request and replace the old one.
        request = new JoinGameRequest(authToken, request.playerColor(), request.gameID());

        // ensure we have a good request. Taken and modified from loginUser.
        // if playerColor is null, we did not get a valid enum.
        if (request.authToken() == null || request.playerColor() == null || request.authToken().isEmpty()
                || request.gameID() == null) {

            // see Web API on MasterLS.
            context.status(400);
            context.json(serializer.toJson(Map.of("message", "Error: bad request")));
            return;
        }

        try {
            GameService service = new GameService(authDAO, gameDAO);
            service.joinGame(request);
            context.status(200);
            context.contentType("application/json");
        } catch (NonexistentGameException ex) {
            context.status(400);
            context.json(serializer.toJson(Map.of("message", ex.getMessage())));
        } catch (NonexistentAuthException ex) {
            context.status(401);
            context.json(serializer.toJson(Map.of("message", ex.getMessage())));
        } catch (GameTakenException ex) {
            context.status(403);
            context.json(serializer.toJson(Map.of("message", ex.getMessage())));
        } catch (Exception ex) {
            context.status(500);
            context.json(serializer.toJson(Map.of("message", "Error: " + ex.getMessage())));
        }
    }
    // HANDLERS END *****************************************************************

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
