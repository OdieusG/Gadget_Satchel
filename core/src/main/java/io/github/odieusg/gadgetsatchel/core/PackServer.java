package io.github.odieusg.gadgetsatchel.core;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * A tiny web server that only hands out the item pack. Runs on its own thread and port,
 * separate from the Minecraft port, and serves nothing else.
 */
public final class PackServer {
    private HttpServer server;
    private int port = -1;

    /**
     * Starts (or restarts) the server on {@code port}; 0 stops it.
     * Returns null on success or an error message.
     */
    public synchronized String ensure(int wantedPort, PackFile pack, Consumer<String> log) {
        if (wantedPort == port && (server != null || wantedPort == 0)) {
            return null;
        }
        stop();
        if (wantedPort == 0 || pack == null) {
            port = wantedPort;
            return null;
        }
        try {
            HttpServer created = HttpServer.create(new InetSocketAddress(wantedPort), 16);
            String path = "/" + pack.fileName();
            created.createContext("/", exchange -> {
                try (exchange) {
                    boolean head = "HEAD".equals(exchange.getRequestMethod());
                    if (!path.equals(exchange.getRequestURI().getPath())
                            || !(head || "GET".equals(exchange.getRequestMethod()))) {
                        exchange.sendResponseHeaders(404, -1);
                        return;
                    }
                    byte[] data = pack.rawBytes();
                    exchange.getResponseHeaders().set("Content-Type", "application/zip");
                    exchange.sendResponseHeaders(200, head ? -1 : data.length);
                    if (!head) {
                        try (OutputStream out = exchange.getResponseBody()) {
                            out.write(data);
                        }
                    }
                }
            });
            created.setExecutor(Executors.newFixedThreadPool(2, runnable -> {
                Thread thread = new Thread(runnable, GadgetSatchel.MOD_NAME + " pack server");
                thread.setDaemon(true);
                return thread;
            }));
            created.start();
            server = created;
            port = wantedPort;
            log.accept(GadgetSatchel.MOD_NAME + " is serving its resource pack on port " + wantedPort + " (" + path + ")");
            return null;
        } catch (IOException | RuntimeException exception) {
            port = wantedPort;
            return "Could not start the resource pack server on port " + wantedPort + ": " + exception.getMessage();
        }
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        port = -1;
    }

    public synchronized boolean running() {
        return server != null;
    }
}
