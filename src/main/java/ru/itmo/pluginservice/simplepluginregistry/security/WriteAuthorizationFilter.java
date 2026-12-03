package ru.itmo.pluginservice.simplepluginregistry.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;

@Component
public class WriteAuthorizationFilter extends OncePerRequestFilter {
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final URI sessionUri;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WriteAuthorizationFilter(@Value("${registry.auth-url:http://meet:6080/meet/api/v1/rooms?maxItems=1}") URI sessionUri) {
        this.sessionUri = sessionUri;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return SAFE_METHODS.contains(request.getMethod())
                || !request.getRequestURI().startsWith(request.getContextPath() + "/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        HttpRequest sessionRequest = HttpRequest.newBuilder(sessionUri)
                .timeout(Duration.ofSeconds(3))
                .header("Authorization", authorization)
                .GET()
                .build();
        try {
            HttpResponse<String> session = client.send(sessionRequest, HttpResponse.BodyHandlers.ofString());
            if (session.statusCode() != HttpServletResponse.SC_OK) {
                reject(response, session.statusCode());
                return;
            }
            HttpRequest profileRequest = HttpRequest.newBuilder(sessionUri.resolve("/meet/internal-api/v1/users/me"))
                    .timeout(Duration.ofSeconds(3))
                    .header("Authorization", authorization)
                    .GET()
                    .build();
            HttpResponse<String> profile = client.send(profileRequest, HttpResponse.BodyHandlers.ofString());
            if (profile.statusCode() != HttpServletResponse.SC_OK) {
                reject(response, profile.statusCode());
                return;
            }
            JsonNode user = objectMapper.readTree(profile.body());
            JsonNode userId = user.path("userId");
            JsonNode role = user.path("role");
            JsonNode registrationDate = user.path("registrationDate");
            if (!userId.isString() || userId.asString().isBlank() || !role.isString()
                    || !registrationDate.isIntegralNumber() || registrationDate.asLong() <= 0
                    || !Set.of("admin", "room_manager", "room_member").contains(role.asString())) {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                return;
            }
            request.setAttribute("registryUser", new AuthenticatedUser(userId.asString(), role.asString(), registrationDate.asLong()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        } catch (IOException | RuntimeException exception) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status) throws IOException {
        if (status == HttpServletResponse.SC_UNAUTHORIZED || status == HttpServletResponse.SC_FORBIDDEN) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        } else {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
    }
}
