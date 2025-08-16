package com.batsignals.repository;

import com.batsignals.dto.ConnectionData;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import io.micronaut.context.annotation.Value;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.util.Optional;

@Singleton
public class RedisRepository {
    
    private final RedisCommands<String, String> syncCommands;
    private final long userTtlSeconds;
    private final ObjectMapper objectMapper;


    public RedisRepository ( StatefulRedisConnection<String, String> connection, @Value("${app.user-ttl-seconds}") long userTtlSeconds, ObjectMapper objectMapper) {
        this.syncCommands = connection.sync();
        this.userTtlSeconds = userTtlSeconds;
        this.objectMapper = objectMapper;
    }

    public void saveUserConnection(String username, String encryptedIp, String encryptedPin) {
        try {
            ConnectionData data = new ConnectionData(encryptedIp, encryptedPin);
            String jsonData = objectMapper.writeValueAsString(data);
            syncCommands.setex(username, userTtlSeconds, jsonData);
        } catch (IOException e) {
            throw new RuntimeException("Error al serializar datos para Redis", e);
        }
    }

    public Optional<String> findUserConnection(String username) {
        return Optional.ofNullable(syncCommands.get(username));
    }
}
