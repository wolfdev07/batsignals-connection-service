package com.batsignals.dto;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.serde.annotation.Serdeable;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Serdeable
@Introspected
public record RegisterRequest(
    @NotBlank(message = "El nombre de usuario no puede estar vacío.")
    @Pattern(regexp = "^[a-zA-Z0-9]+$", message = "El nombre de usuario solo puede contener letras y números.")
    String username,

    @NotBlank(message = "El PIN no puede estar vacío.")
    @Size(min = 4, max = 4, message = "El PIN debe tener exactamente 4 caracteres.")
    String pin
) {}
