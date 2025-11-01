package com.example.awssecrets.config;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.secretsmanager.AWSSecretsManager;
import com.amazonaws.services.secretsmanager.AWSSecretsManagerClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AwsSecretsManagerConfig {

    private static final Logger logger = LoggerFactory.getLogger(AwsSecretsManagerConfig.class);

    @Value("${aws.region:us-east-1}")
    private String awsRegion;

    @Value("${aws.access-key:}")
    private String accessKey;

    @Value("${aws.secret-key:}")
    private String secretKey;

    @Bean
    public AWSSecretsManager awsSecretsManager() {
        logger.info("=======================================================");
        logger.info("Configurando AWS Secrets Manager Cliente");
        logger.info("=======================================================");
        logger.info("Región AWS: {}", awsRegion);
        
        AWSSecretsManagerClientBuilder builder = AWSSecretsManagerClientBuilder.standard()
                .withRegion(Regions.fromName(awsRegion));

        // Si se proporcionan credenciales explícitas, usarlas
        // Si no, usar la cadena de credenciales por defecto (IAM roles, variables de entorno, etc.)
        if (accessKey != null && !accessKey.isEmpty() && 
            secretKey != null && !secretKey.isEmpty()) {
            logger.info("Usando credenciales explícitas desde application.properties");
            logger.info("Access Key ID: {}***", accessKey.substring(0, Math.min(4, accessKey.length())));
            BasicAWSCredentials awsCreds = new BasicAWSCredentials(accessKey, secretKey);
            builder.withCredentials(new AWSStaticCredentialsProvider(awsCreds));
        } else {
            logger.info("Usando DefaultAWSCredentialsProviderChain");
            logger.info("Buscando credenciales en:");
            logger.info("  1. Variables de entorno (AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY)");
            logger.info("  2. Archivo ~/.aws/credentials");
            logger.info("  3. IAM Roles (EC2/ECS/Lambda)");
            
            // Verificar si las variables de entorno están presentes
            String envAccessKey = System.getenv("AWS_ACCESS_KEY_ID");
            String envRegion = System.getenv("AWS_REGION");
            
            if (envAccessKey != null && !envAccessKey.isEmpty()) {
                logger.info("✓ Variable de entorno AWS_ACCESS_KEY_ID encontrada: {}***", 
                    envAccessKey.substring(0, Math.min(4, envAccessKey.length())));
            } else {
                logger.warn("✗ Variable de entorno AWS_ACCESS_KEY_ID NO encontrada");
            }
            
            if (envRegion != null && !envRegion.isEmpty()) {
                logger.info("✓ Variable de entorno AWS_REGION encontrada: {}", envRegion);
            } else {
                logger.info("  Variable de entorno AWS_REGION no encontrada (usando default: {})", awsRegion);
            }
            
            builder.withCredentials(DefaultAWSCredentialsProviderChain.getInstance());
        }

        logger.info("AWS Secrets Manager Cliente configurado exitosamente");
        logger.info("=======================================================");
        
        return builder.build();
    }
}
