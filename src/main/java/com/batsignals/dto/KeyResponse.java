package com.batsignals.dto;

import io.micronaut.serde.annotation.Serdeable;


@Serdeable
public record KeyResponse(String key) {}
