package ru.itmo.pluginservice.simplepluginregistry.security;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class WriteAuthorizationFilterTest {
    private HttpServer server;
    private WriteAuthorizationFilter filter;
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> body = new AtomicReference<>("{\"userId\":\"alice\",\"role\":\"room_member\",\"registrationDate\":123}");

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        com.sun.net.httpserver.HttpHandler handler = exchange -> {
            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            int code = ("Bearer valid".equals(authorization)
                    || ("Bearer temporary".equals(authorization) && exchange.getRequestURI().getPath().endsWith("/me")))
                    ? status.get() : 401;
            byte[] responseBody = code == 200 ? body.get().getBytes() : new byte[0];
            exchange.sendResponseHeaders(code, responseBody.length == 0 ? -1 : responseBody.length);
            if (responseBody.length > 0) exchange.getResponseBody().write(responseBody);
            exchange.close();
        };
        server.createContext("/session", handler);
        server.createContext("/meet/internal-api/v1/users/me", handler);
        server.start();
        filter = new WriteAuthorizationFilter(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/session"));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void readsArePublic() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(new MockHttpServletRequest("GET", "/v1/plugins"), new MockHttpServletResponse(), chain);
        assertNotNull(chain.getRequest());
    }

    @Test
    void writesRequireAValidSession() throws Exception {
        for (String token : new String[]{"", "Bearer invalid", "Bearer temporary"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/plugins");
            request.addHeader("Authorization", token);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(request, response, chain);
            assertEquals(401, response.getStatus());
            assertNull(chain.getRequest());
        }

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/plugins");
        request.addHeader("Authorization", "Bearer valid");
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertNotNull(chain.getRequest());
        assertEquals(new AuthenticatedUser("alice", "room_member", 123L), request.getAttribute("registryUser"));
    }

    @Test
    void malformedIdentityDoesNotPermitWrites() throws Exception {
        for (String invalid : new String[]{"not-json", "{}", "{\"userId\":\"alice\",\"role\":\"unknown\"}"}) {
            body.set(invalid);
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/plugins");
            request.addHeader("Authorization", "Bearer valid");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(request, response, chain);
            assertEquals(503, response.getStatus());
            assertNull(chain.getRequest());
        }
    }

    @Test
    void authenticationFailureDoesNotPermitWrites() throws Exception {
        status.set(503);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/plugins");
        request.addHeader("Authorization", "Bearer valid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertEquals(503, response.getStatus());
        assertNull(chain.getRequest());
    }
}
