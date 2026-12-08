package com.neo4j.docker.utils;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.Map;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.Testcontainers;

/**
 * Runs a HTTP Server with to allow integration testing
 */
public class HttpServerTestExtension implements AfterEachCallback, BeforeEachCallback {
    /** The port containers connect to (host.testcontainers.internal:3000); the neo4j images hard-code it. */
    public static final int CONTAINER_PORT = 3000;
    // Surefire forks run test classes in parallel on one network namespace, so each fork needs its own local port.
    // fork.number is set from the surefire argLine in pom.xml.
    public final int PORT = CONTAINER_PORT + Integer.getInteger("fork.number", 1) - 1;
    private HttpServer server;

    /** Makes this server reachable from containers as host.testcontainers.internal:{@link #CONTAINER_PORT}. */
    public void exposeToContainers() {
        Testcontainers.exposeHostPorts(Map.of(PORT, CONTAINER_PORT));
    }

    @Override
    public void beforeEach(ExtensionContext extensionContext) throws Exception {
        server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.setExecutor(null); // creates a default executor
        server.start();
    }

    @Override
    public void afterEach(ExtensionContext extensionContext) throws Exception {
        if (server != null) {
            server.stop(5); // waits up to 5 seconds to stop serving http requests
        }
    }

    // Register a handler to provide desired behaviour on a specific uri path
    public void registerHandler(String uriToHandle, HttpHandler httpHandler) {
        if (!uriToHandle.startsWith("/")) {
            uriToHandle = '/' + uriToHandle;
        }
        server.createContext(uriToHandle, httpHandler);
    }

    public void unregisterEndpoint(String endpoint) {
        if (!endpoint.startsWith("/")) {
            endpoint = '/' + endpoint;
        }
        try {
            server.removeContext(endpoint);
        } catch (IllegalArgumentException iex) {
            // there was nothing registered to that endpoint so action is a NOP.
        }
    }
}
