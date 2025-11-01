package com.example.awssecrets;

import com.example.awssecrets.service.SecretsManagerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AwsSecretsManagerApplication {

    private static final Logger logger = LoggerFactory.getLogger(AwsSecretsManagerApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(AwsSecretsManagerApplication.class, args);
    }

    @Bean
    public CommandLineRunner testAwsConnection(SecretsManagerService secretsManagerService) {
        return args -> {
            logger.info("=======================================================");
            logger.info("Probando conexión con AWS Secrets Manager...");
            logger.info("=======================================================");
            
            try {
                // Intentar listar secretos para verificar la conexión
                logger.info("Intentando listar secretos disponibles...");
                java.util.List<String> secrets = secretsManagerService.listSecrets();
                
                if (secrets.isEmpty()) {
                    logger.warn("Conexión exitosa, pero no hay secretos disponibles en esta región");
                    logger.info("Para crear un secreto, ve a:");
                    logger.info("https://console.aws.amazon.com/secretsmanager/");
                } else {
                    logger.info("✓ Conexión exitosa! Secretos encontrados: {}", secrets.size());
                    secrets.forEach(secret -> logger.info("  - {}", secret));
                }
                
            } catch (Exception e) {
                logger.error("✗ Error al conectar con AWS Secrets Manager");
                logger.error("Mensaje de error: {}", e.getMessage());
                logger.error("Verifica que:");
                logger.error("  1. Las credenciales AWS_ACCESS_KEY_ID y AWS_SECRET_ACCESS_KEY sean correctas");
                logger.error("  2. La región AWS_REGION sea correcta (actual: {})", System.getenv("AWS_REGION"));
                logger.error("  3. Las credenciales tengan permisos de Secrets Manager");
                logger.error("  4. Tu conexión a internet funcione correctamente");
            }
            
            logger.info("=======================================================");
        };
    }
}
