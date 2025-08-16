package com.batsignals.client;

import com.batsignals.dto.KeyResponse;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.client.annotation.Client;

@Client("${app.kms.url}")
public interface KmsClient {

    @Get("/keys/current")
    KeyResponse getCurrentKey();
}
