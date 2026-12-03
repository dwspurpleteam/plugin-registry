package ru.itmo.pluginservice.simplepluginregistry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdatePluginOwnerRequest(
        @NotBlank @Size(min = 5, max = 20) @Pattern(regexp = "[a-z0-9_]+") String userId
) {
}
