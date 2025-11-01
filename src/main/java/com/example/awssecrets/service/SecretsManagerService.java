package com.example.awssecrets.service;

import com.amazonaws.services.secretsmanager.AWSSecretsManager;
import com.amazonaws.services.secretsmanager.model.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class SecretsManagerService {

    private static final Logger logger = LoggerFactory.getLogger(SecretsManagerService.class);

    @Autowired
    private AWSSecretsManager secretsManager;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Obtiene un secreto completo desde AWS Secrets Manager
     * @param secretName Nombre del secreto en AWS Secrets Manager
     * @return El valor del secreto como String
     */
    public String getSecret(String secretName) {
        try {
            GetSecretValueRequest request = new GetSecretValueRequest()
                    .withSecretId(secretName);

            GetSecretValueResult result = secretsManager.getSecretValue(request);
            
            // El secreto puede estar en SecretString o SecretBinary
            if (result.getSecretString() != null) {
                logger.info("Secreto '{}' recuperado exitosamente", secretName);
                return result.getSecretString();
            } else {
                // Si es binario, convertir a String
                logger.info("Secreto '{}' recuperado como binario", secretName);
                return new String(result.getSecretBinary().array());
            }
        } catch (ResourceNotFoundException e) {
            logger.error("El secreto '{}' no fue encontrado", secretName, e);
            throw new RuntimeException("Secreto no encontrado: " + secretName, e);
        } catch (InvalidRequestException e) {
            logger.error("Solicitud inválida para el secreto '{}'", secretName, e);
            throw new RuntimeException("Solicitud inválida: " + e.getMessage(), e);
        } catch (InvalidParameterException e) {
            logger.error("Parámetro inválido para el secreto '{}'", secretName, e);
            throw new RuntimeException("Parámetro inválido: " + e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Error al recuperar el secreto '{}'", secretName, e);
            throw new RuntimeException("Error al recuperar secreto: " + e.getMessage(), e);
        }
    }

    /**
     * Obtiene un secreto y lo parsea como JSON
     * @param secretName Nombre del secreto en AWS Secrets Manager
     * @return Map con las claves-valores del secreto JSON
     */
    public Map<String, String> getSecretAsJson(String secretName) {
        try {
            String secretString = getSecret(secretName);
            JsonNode jsonNode = objectMapper.readTree(secretString);
            
            Map<String, String> secretMap = new HashMap<>();
            jsonNode.fields().forEachRemaining(entry -> {
                secretMap.put(entry.getKey(), entry.getValue().asText());
            });
            
            return secretMap;
        } catch (Exception e) {
            logger.error("Error al parsear el secreto '{}' como JSON", secretName, e);
            throw new RuntimeException("Error al parsear secreto como JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Obtiene un valor específico de un secreto JSON
     * @param secretName Nombre del secreto en AWS Secrets Manager
     * @param key Clave del valor a obtener
     * @return El valor de la clave especificada
     */
    public String getSecretValue(String secretName, String key) {
        Map<String, String> secretMap = getSecretAsJson(secretName);
        String value = secretMap.get(key);
        
        if (value == null) {
            logger.warn("La clave '{}' no existe en el secreto '{}'", key, secretName);
            throw new RuntimeException("Clave no encontrada: " + key);
        }
        
        return value;
    }

    /**
     * Lista todos los secretos (opcional)
     * @return Lista de nombres de secretos
     */
    public java.util.List<String> listSecrets() {
        try {
            ListSecretsRequest request = new ListSecretsRequest();
            ListSecretsResult result = secretsManager.listSecrets(request);
            
            return result.getSecretList().stream()
                    .map(SecretListEntry::getName)
                    .collect(java.util.stream.Collectors.toList());
        } catch (Exception e) {
            logger.error("Error al listar secretos", e);
            throw new RuntimeException("Error al listar secretos: " + e.getMessage(), e);
        }
    }
}
