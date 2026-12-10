package battleships;

import battleships.rest.GameResource;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;

import java.net.URI;
import java.util.concurrent.CountDownLatch;

public final class BattleshipsServer {
    private BattleshipsServer() { }

    public static void main(String[] args) throws Exception {
        String dataDirectory = System.getenv().getOrDefault("BATTLESHIPS_DATA_DIR", "data");
        System.setProperty("battleships.data.dir", dataDirectory);
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        String host = System.getenv().getOrDefault("HOST", "127.0.0.1");
        ResourceConfig config = new ResourceConfig(GameResource.class);
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(
                URI.create("http://" + host + ":" + port + "/api/"), config, false);
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        server.start();
        System.out.println("Battleships REST API disponibile su http://localhost:" + port + "/api/games");
        new CountDownLatch(1).await();
    }
}
