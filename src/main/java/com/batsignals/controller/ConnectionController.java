package com.batsignals.controller;

import com.batsignals.client.KmsClient;
import com.batsignals.dto.ConnectionData;
import com.batsignals.dto.LookupRequest;
import com.batsignals.dto.RegisterRequest;
import com.batsignals.repository.RedisRepository;
import com.batsignals.service.EncryptionService;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.*;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.serde.ObjectMapper;

import jakarta.validation.Valid;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Controller
@ExecuteOn(TaskExecutors.BLOCKING)
public class ConnectionController {
    
    private final RedisRepository redisRepository;
    private final KmsClient kmsClient;
    private final EncryptionService encryptionService;
    private final ObjectMapper objectMapper;

    public ConnectionController(RedisRepository redisRepository, KmsClient kmsClient, EncryptionService encryptionService, ObjectMapper objectMapper) {
        this.redisRepository = redisRepository;
        this.kmsClient = kmsClient;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
    }

    /**
     * @param registerRequest
     * @param request
     * @return Registro existoso, o error.
     */
    @Post("/register")
    public HttpResponse<?> register (@Body @Valid RegisterRequest registerRequest, HttpRequest<?> request) {
        
        String username = registerRequest.username();

        if (redisRepository.findUserConnection(username).isPresent()) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(Map.of("error", "El nombre de usuario ya registrado."));
        }

        String clientIp = request.getRemoteAddress().getAddress().getHostAddress();

        // I. Obtener la clave de encriptación del KMS
        String encryptionKey = kmsClient.getCurrentKey().key();

        // II. Encriptar la IP y el PIN
        String encryptedIp = encryptionService.encrypt(clientIp, encryptionKey);
        String encryptedPin = encryptionService.encrypt(registerRequest.pin(), encryptionKey);

        // III. Persistir en REDIS
        redisRepository.saveUserConnection(username, encryptedIp, encryptedPin);

        System.out.printf("Usuario '%s' registrado con IP y PIN encriptados.%n", username);
        return HttpResponse.ok(Map.of("status", "Registrado Satisfactoriamente"));
    }

    
    /**
     * @param username
     * @return User encripted connection
     */
    @Post("/lookup/{username}")
    public HttpResponse<?> lookup(String username, @Body @Valid LookupRequest lookupRequest) {
        Optional<String> connectionJson = redisRepository.findUserConnection(username);
        
        if (connectionJson.isEmpty()) {
            return HttpResponse.notFound(Map.of("error", "Usuario no encontrado"));
        }

        try {
            ConnectionData data = objectMapper.readValue(connectionJson.get(), ConnectionData.class);
            String encryptionKey = kmsClient.getCurrentKey().key();
            String decryptedPin = encryptionService.decrypt(data.encryptedPin(), encryptionKey);

            if (!decryptedPin.equals(lookupRequest.pin())) {
                return HttpResponse.unauthorized().body(Map.of("error", "PIN incorrecto"));
            }
            // Si el PIN es correcto, devolvemos la información de conexión.
            return HttpResponse.ok(Map.of("connectionInfo", data.encryptedIp()));
        } catch (IOException e) {
            System.err.println("Error al deserializar datos de Redis para el usuario: " + username);
            return HttpResponse.serverError(Map.of("error", "No se pudieron procesar los datos del usuario."));
        } catch (RuntimeException e) {
            // Captura errores de desencriptación (posiblemente por rotación de clave o ataque)
            System.err.println("Error de seguridad al procesar la búsqueda para: " + username + ". Causa: " + e.getMessage());
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(Map.of("error", "No se pudo verificar la solicitud."));
        }
    }
}
