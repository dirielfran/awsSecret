# AWS Secrets Manager - Spring Boot Application

Aplicación Spring Boot 17 que consume secretos desde AWS Secrets Manager.

## Requisitos Previos

- Java 17 o superior
- Maven 3.6+
- Cuenta de AWS con acceso a Secrets Manager
- Credenciales de AWS configuradas

## Configuración de Credenciales AWS

### Opción 1: Variables de Entorno (Recomendado)
```bash
export AWS_ACCESS_KEY_ID=tu-access-key
export AWS_SECRET_ACCESS_KEY=tu-secret-key
export AWS_REGION=us-east-1
```

### Opción 2: Archivo de Credenciales
Crea un archivo en `~/.aws/credentials`:
```ini
[default]
aws_access_key_id = tu-access-key
aws_secret_access_key = tu-secret-key
```

Y en `~/.aws/config`:
```ini
[default]
region = us-east-1
```

### Opción 3: IAM Roles (si ejecutas en EC2/ECS/Lambda)
Si ejecutas la aplicación en una instancia EC2, ECS o Lambda, puedes usar IAM roles.

## Crear un Secreto en AWS Secrets Manager

1. Ve a la consola de AWS Secrets Manager
2. Clic en "Store a new secret"
3. Selecciona "Other type of secret"
4. Por ejemplo, crea un secreto JSON:
```json
{
  "username": "admin",
  "password": "password123",
  "database": "mydb"
}
```
5. Asigna un nombre al secreto (ej: `my-app-secrets`)
6. Completa el proceso

## Ejecutar la Aplicación

```bash
mvn clean install
mvn spring-boot:run
```

O ejecutar el JAR:
```bash
mvn clean迷惑 package
java -jar target/aws-secrets-manager-app-1.0.0.jar
```

## Endpoints de la API

### 1. Obtener un secreto completo
```bash
GET http://localhost:8080/api/secrets/{secretName}
```

Ejemplo:
```bash
curl http://localhost:8080/api/secrets/my-app-secrets
```

### 2. Obtener un secreto como JSON
```bash
GET http://localhost:8080/api/secrets/{secretName}/json
```

### 3. Obtener un valor específico de un secreto JSON
```bash
GET http://localhost:8080/api/secrets/{secretName}/{key}
```

Ejemplo:
```bash
curl http://localhost:8080/api/secrets/my-app-secrets/username
```

### 4. Listar todos los secretos
```bash
GET http://localhost:8080/api/secrets
```

## Uso en el Código

```java
@Autowired
private SecretsManagerService secretsManagerService;

public void example() {
    String secret = secretsManagerService.getSecret("my-app-secrets");
    Map<String, String> secretMap = secretsManagerService.getSecretAsJson("my-app-secrets");
    String username = secretsManagerService.getSecretValue("my-app-secrets", "username");
}
```

## Permisos IAM Necesarios

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "secretsmanager:GetSecretValue",
        "secretsmanager:DescribeSecret",
        "secretsmanager:ListSecrets"
      ],
      "Resource": "*"
    }
  ]
}
```
