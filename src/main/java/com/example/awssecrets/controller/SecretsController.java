package com.example.awssecrets.controller;

import com.example.awssecrets.service.SecretsManagerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/secrets")
public class SecretsController {

    @Autowired
    private SecretsManagerService secretsManagerService;

    /**
     * Obtiene un secreto completo
     * GET /api/secrets/{secretName}
     */
    @GetMapping("/{secretName}")
    public ResponseEntity<Map<String, Object>> getSecret(
            @PathVariable String secretName) {
        try {
            String secret = secretsManagerService.getSecret(secretName);
            Map<String, Object> response = new HashMap<>();
            response.put("secretName", secretName);
            response.put("secretValue", secret);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Obtiene un secreto como JSON con todas sus claves
     * GET /api/secrets/{secretName}/json
     */
    @GetMapping("/{secretName}/json")
    public ResponseEntity<Map<String, Object>> getSecretAsJson(
            @PathVariable String secretName) {
        try {
            Map<String, String> secretMap = secretsManagerService.getSecretAsJson(secretName);
            Map<String, Object> response = new HashMap<>();
            response.put("secretName", secretName);
            response.put("values", secretMap);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Obtiene un valor específico de un secreto JSON
     * GET /api/secrets/{secretName}/{key}
     */
    @GetMapping("/{secretName}/{key}")
    public ResponseEntity<Map<String, Object>> getSecretValue(
            @PathVariable String secretName,
            @PathVariable String key) {
        try {
            String value = secretsManagerService.getSecretValue(secretName, key);
            Map<String, Object> response = new HashMap<>();
            response.put("secretName", secretName);
            response.put("key", key);
            response.put("value", value);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Lista todos los secretos disponibles
     * GET /api/secrets
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listSecrets() {
        try {
            List<String> secrets = secretsManagerService.listSecrets();
            Map<String, Object> response = new HashMap<>();
            response.put("secrets", secrets);
            response.put("count", secrets.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }
}
