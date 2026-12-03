package ru.itmo.pluginservice.simplepluginregistry.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class MeetUserDirectory {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final URI sessionUri;

    public MeetUserDirectory(@Value("${registry.auth-url:http://meet:6080/meet/internal-api/v1/users/me}") URI sessionUri) {
        this.sessionUri = sessionUri;
    }

    public void requireUser(String userId, String authorization) {
        URI userUri = sessionUri.resolve("/meet/api/v1/users/" + userId);
        HttpRequest request = HttpRequest.newBuilder(userUri).timeout(Duration.ofSeconds(3))
                .header("Authorization", authorization).GET().build();
        int status;
        try {
            status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User directory is unavailable");
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User directory is unavailable");
        }
        if (status == 404) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User does not exist");
        }
        if (status != 200) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User directory is unavailable");
        }
    }
}
