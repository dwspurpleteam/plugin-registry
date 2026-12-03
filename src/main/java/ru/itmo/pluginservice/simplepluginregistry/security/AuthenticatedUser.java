package ru.itmo.pluginservice.simplepluginregistry.security;

public record AuthenticatedUser(String userId, String role) {
    public boolean isAdmin() {
        return "admin".equals(role);
    }
}
