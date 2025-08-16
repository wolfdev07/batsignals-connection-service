package com.batsignals.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record ConnectionData(String encryptedIp, String encryptedPin) {}
