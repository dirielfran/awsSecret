# 📚 DOCUMENTACIÓN COMPLETA DEL PROYECTO - AWS Secrets Manager Spring Boot

## 📋 Índice

1. [Descripción General](#descripción-general)
2. [Estructura del Proyecto](#estructura-del-proyecto)
3. [Configuración y Dependencias](#configuración-y-dependencias)
4. [Componentes del Proyecto](#componentes-del-proyecto)
5. [Flujo de Funcionamiento Detallado](#flujo-de-funcionamiento-detallado)
6. [Endpoints REST API](#endpoints-rest-api)
7. [Configuración de Credenciales AWS](#configuración-de-credenciales-aws)
8. [Seguridad y Buenas Prácticas](#seguridad-y-buenas-prácticas)
9. [Guía de Uso](#guía-de-uso)

---

## Descripción General

Este es un proyecto Spring Boot que consume secretos desde **AWS Secrets Manager**, proporcionando una API REST para acceder a credenciales almacenadas de forma segura en la nube de Amazon.

### Características Principales

- ✅ Integración completa con AWS Secrets Manager
- ✅ API REST para listar, obtener y parsear secretos
- ✅ Soporte para secretos en formato JSON
- ✅ Múltiples métodos de autenticación AWS
- ✅ Logging detallado para debugging
- ✅ Manejo robusto de errores
- ✅ Arquitectura limpia (Controller → Service → AWS)

### Stack Tecnológico

- **Java 17** - Lenguaje de programación
- **Spring Boot 3.2.0** - Framework de aplicación
- **AWS SDK Java 1.12.565** - Integración con AWS
- **Maven** - Gestión de dependencias
- **SLF4J + Logback** - Logging
- **Jackson** - Procesamiento JSON

---

## Estructura del Proyecto

```
awsSecret/
├── pom.xml                          # Configuración de Maven
├── .gitignore                       # Archivos que no se suben a Git
├── .env                             # Variables de entorno (local)
├── README.md                        # Documentación básica
├── DOCUMENTACION_COMPLETA.md        # Este documento
└── src/
    └── main/
        ├── java/com/example/awssecrets/
        │   ├── AwsSecretsManagerApplication.java    # Clase principal
        │   ├── config/
        │   │   ├── AwsSecretsManagerConfig.java     # Configuración de AWS
        │   │   └── ObjectMapperConfig.java          # Configuración JSON
        │   ├── controller/
        │   │   └── SecretsController.java           # Endpoints REST
        │   └── service/
        │       └── SecretsManagerService.java       # Lógica de negocio
        └── resources/
            └── application.properties               # Configuración de la app
```

---

## Configuración y Dependencias

### pom.xml

El archivo `pom.xml` define las dependencias y configuración del proyecto Maven.

#### Propiedades

```xml
<properties>
    <java.version>17</java.version>
    <maven.compiler.source>17</maven.compiler.source>
    <maven.compiler.target>17</maven.compiler.target>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <aws-java-sdk-secretsmanager.version>1.12.565</aws-java-sdk-secretsmanager.version>
</properties>
```

- **java.version**: Versión de Java a usar (17)
- **maven.compiler.source/target**: Configuración del compilador
- **project.build.sourceEncoding**: Encoding UTF-8 para soporte de caracteres especiales
- **aws-java-sdk-secretsmanager.version**: Versión del SDK de AWS

#### Dependencias Principales

| Dependencia | Propósito |
|-------------|-----------|
| `spring-boot-starter-web` | Crea APIs REST, incluye Tomcat, Spring MVC, Jackson |
| `aws-java-sdk-secretsmanager` | SDK de AWS para interactuar con Secrets Manager |
| `aws-java-sdk-core` | Núcleo del SDK de AWS (autenticación, regiones, etc.) |
| `lombok` | Reduce código repetitivo (getters, setters, constructores) |
| `spring-boot-configuration-processor` | Ayuda con autocompletado en IDEs |
| `spring-boot-starter-test` | Herramientas para testing (JUnit, Mockito) |

#### Plugins de Maven

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.11.0</version>
    <configuration>
        <source>17</source>
        <target>17</target>
        <release>17</release>
    </configuration>
</plugin>

<plugin>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-maven-plugin</artifactId>
</plugin>
```

---

## Componentes del Proyecto

### 1. AwsSecretsManagerApplication.java

**Ubicación**: `src/main/java/com/example/awssecrets/AwsSecretsManagerApplication.java`

**Responsabilidad**: Clase principal que arranca la aplicación Spring Boot.

#### Características

- `@SpringBootApplication`: Anotación que combina `@Configuration`, `@EnableAutoConfiguration` y `@ComponentScan`
- Inicializa el contenedor de Spring
- Configura automáticamente componentes necesarios

#### Método principal

```java
public static void main(String[] args) {
    SpringApplication.run(AwsSecretsManagerApplication.class, args);
}
```

#### CommandLineRunner - Health Check Automático

Se ejecuta automáticamente al iniciar la aplicación:

```java
@Bean
public CommandLineRunner testAwsConnection(SecretsManagerService secretsManagerService) {
    return args -> {
        logger.info("Probando conexión con AWS Secrets Manager...");
        
        try {
            java.util.List<String> secrets = secretsManagerService.listSecrets();
            
            if (secrets.isEmpty()) {
                logger.warn("Conexión exitosa, pero no hay secretos disponibles");
            } else {
                logger.info("✓ Conexión exitosa! Secretos encontrados: {}", secrets.size());
                secrets.forEach(secret -> logger.info("  - {}", secret));
            }
        } catch (Exception e) {
            logger.error("✗ Error al conectar con AWS Secrets Manager");
            logger.error("Verifica credenciales, región y permisos");
        }
    };
}
```

**Propósito**: Verificar que la conexión a AWS funcione correctamente al arrancar la aplicación.

---

### 2. AwsSecretsManagerConfig.java

**Ubicación**: `src/main/java/com/example/awssecrets/config/AwsSecretsManagerConfig.java`

**Responsabilidad**: Configurar el cliente de AWS Secrets Manager.

#### Inyección de Configuración

```java
@Value("${aws.region:us-east-1}")
private String awsRegion;

@Value("${aws.access-key:}")
private String accessKey;

@Value("${aws.secret-key:}")
private String secretKey;
```

- Lee valores desde `application.properties`
- El símbolo `:` indica valores por defecto

#### Bean de AWS Secrets Manager

```java
@Bean
public AWSSecretsManager awsSecretsManager() {
    AWSSecretsManagerClientBuilder builder = AWSSecretsManagerClientBuilder.standard()
            .withRegion(Regions.fromName(awsRegion));

    if (accessKey != null && !accessKey.isEmpty() && 
        secretKey != null && !secretKey.isEmpty()) {
        // Usar credenciales explícitas
        BasicAWSCredentials awsCreds = new BasicAWSCredentials(accessKey, secretKey);
        builder.withCredentials(new AWSStaticCredentialsProvider(awsCreds));
    } else {
        // Usar DefaultAWSCredentialsProviderChain
        builder.withCredentials(DefaultAWSCredentialsProviderChain.getInstance());
    }

    return builder.build();
}
```

#### DefaultAWSCredentialsProviderChain

Este provider busca credenciales en el siguiente orden:

1. **Variables de entorno**: `AWS_ACCESS_KEY_ID` y `AWS_SECRET_ACCESS_KEY`
2. **Propiedades del sistema**: `aws.accessKeyId` y `aws.secretKey`
3. **Web Identity Token**: Para roles de Kubernetes/EKS
4. **Archivo de credenciales**: `~/.aws/credentials`
5. **IAM Roles**: Si se ejecuta en EC2/ECS/Lambda

**Ventaja**: No necesitas hardcodear credenciales en el código.

---

### 3. ObjectMapperConfig.java

**Ubicación**: `src/main/java/com/example/awssecrets/config/ObjectMapperConfig.java`

**Responsabilidad**: Configurar Jackson ObjectMapper para parsear JSON.

```java
@Bean
public ObjectMapper objectMapper() {
    return new ObjectMapper();
}
```

**Propósito**: Convertir secretos JSON de AWS en objetos Java (`Map<String, String>`).

---

### 4. SecretsManagerService.java

**Ubicación**: `src/main/java/com/example/awssecrets/service/SecretsManagerService.java`

**Responsabilidad**: Contiene la lógica de negocio para interactuar con AWS Secrets Manager.

#### Método 1: getSecret()

Obtiene un secreto completo como String.

```java
public String getSecret(String secretName) {
    GetSecretValueRequest request = new GetSecretValueRequest()
            .withSecretId(secretName);

    GetSecretValueResult result = secretsManager.getSecretValue(request);
    
    if (result.getSecretString() != null) {
        return result.getSecretString();
    } else {
        return new String(result.getSecretBinary().array());
    }
}
```

**Casos de uso**:
- Secretos en formato texto plano
- Secretos en formato JSON (sin parsear)
- Secretos binarios

**Manejo de errores**:
- `ResourceNotFoundException`: Secreto no existe
- `InvalidRequestException`: Solicitud mal formada
- `InvalidParameterException`: Parámetros inválidos

#### Método 2: getSecretAsJson()

Parsea un secreto como JSON y devuelve un Map.

```java
public Map<String, String> getSecretAsJson(String secretName) {
    String secretString = getSecret(secretName);
    JsonNode jsonNode = objectMapper.readTree(secretString);
    
    Map<String, String> secretMap = new HashMap<>();
    jsonNode.fields().forEachRemaining(entry -> {
        secretMap.put(entry.getKey(), entry.getValue().asText());
    });
    
    return secretMap;
}
```

**Ejemplo**:
```json
AWS devuelve: {"username":"admin","password":"123"}
↓
Este método devuelve: {username="admin", password="123"}
```

#### Método 3: getSecretValue()

Obtiene un valor específico de un secreto JSON.

```java
public String getSecretValue(String secretName, String key) {
    Map<String, String> secretMap = getSecretAsJson(secretName);
    String value = secretMap.get(key);
    
    if (value == null) {
        throw new RuntimeException("Clave no encontrada: " + key);
    }
    
    return value;
}
```

**Ejemplo**:
```
Secreto: {username="admin", password="123"}
getSecretValue("my-secret", "username") → devuelve "admin"
```

#### Método 4: listSecrets()

Lista todos los secretos disponibles en la región.

```java
public java.util.List<String> listSecrets() {
    ListSecretsRequest request = new ListSecretsRequest();
    ListSecretsResult result = secretsManager.listSecrets(request);
    
    return result.getSecretList().stream()
            .map(SecretListEntry::getName)
            .collect(Collectors.toList());
}
```

**Nota**: Solo devuelve nombres, NO los valores (por seguridad).

---

### 5. SecretsController.java

**Ubicación**: `src/main/java/com/example/awssecrets/controller/SecretsController.java`

**Responsabilidad**: Exponer los endpoints REST de la API.

#### Anotaciones Clave

- `@RestController`: Marca la clase como controlador REST (combina `@Controller` + `@ResponseBody`)
- `@RequestMapping("/api/secrets")`: Prefijo base para todos los endpoints

#### Inyección de Dependencia

```java
@Autowired
private SecretsManagerService secretsManagerService;
```

#### Endpoint 1: GET /api/secrets

Lista todos los secretos disponibles.

```java
@GetMapping
public ResponseEntity<Map<String, Object>> listSecrets() {
    List<String> secrets = secretsManagerService.listSecrets();
    Map<String, Object> response = new HashMap<>();
    response.put("secrets", secrets);
    response.put("count", secrets.size());
    return ResponseEntity.ok(response);
}
```

**Ejemplo de respuesta**:
```json
{
  "secrets": ["my-app-secrets", "database-creds"],
  "count": 2
}
```

#### Endpoint 2: GET /api/secrets/{secretName}

Obtiene un secreto completo.

```java
@GetMapping("/{secretName}")
public ResponseEntity<Map<String, Object>> getSecret(
        @PathVariable String secretName) {
    String secret = secretsManagerService.getSecret(secretName);
    Map<String, Object> response = new HashMap<>();
    response.put("secretName", secretName);
    response.put("secretValue", secret);
    return ResponseEntity.ok(response);
}
```

**Ejemplo de petición**:
```
GET http://localhost:8080/api/secrets/my-app-secrets
```

**Ejemplo de respuesta**:
```json
{
  "secretName": "my-app-secrets",
  "secretValue": "{\"username\":\"admin\",\"password\":\"123\"}"
}
```

#### Endpoint 3: GET /api/secrets/{secretName}/json

Obtiene un secreto parseado como JSON.

```java
@GetMapping("/{secretName}/json")
public ResponseEntity<Map<String, Object>> getSecretAsJson(
        @PathVariable String secretName) {
    Map<String, String> secretMap = secretsManagerService.getSecretAsJson(secretName);
    Map<String, Object> response = new HashMap<>();
    response.put("secretName", secretName);
    response.put("values", secretMap);
    return ResponseEntity.ok(response);
}
```

**Ejemplo de respuesta**:
```json
{
  "secretName": "my-app-secrets",
  "values": {
    "username": "admin",
    "password": "123"
  }
}
```

#### Endpoint 4: GET /api/secrets/{secretName}/{key}

Obtiene un valor específico de un secreto.

```java
@GetMapping("/{secretName}/{key}")
public ResponseEntity<Map<String, Object>> getSecretValue(
        @PathVariable String secretName,
        @PathVariable String key) {
    String value = secretsManagerService.getSecretValue(secretName, key);
    Map<String, Object> response = new HashMap<>();
    response.put("secretName", secretName);
    response.put("key", key);
    response.put("value", value);
    return ResponseEntity.ok(response);
}
```

**Ejemplo de petición**:
```
GET http://localhost:8080/api/secrets/my-app-secrets/username
```

**Ejemplo de respuesta**:
```json
{
  "secretName": "my-app-secrets",
  "key": "username",
  "value": "admin"
}
```

---

### 6. application.properties

**Ubicación**: `src/main/resources/application.properties`

**Responsabilidad**: Configuración de la aplicación Spring Boot.

```properties
# Puerto del servidor
server.port=8080

# Configuración de AWS
aws.region=us-east-1

# Logging
logging.level.com.example.awssecrets=INFO
logging.level.com.amazonaws=DEBUG
logging.level.com.amazonaws.auth=DEBUG
logging.level.com.amazonaws.request=DEBUG
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - %msg%n

# Nombre del secreto a usar
app.secret.name=${AWS_SECRET_NAME:my-secret-name}
```

**Configuraciones**:
- `server.port`: Puerto donde corre la aplicación
- `aws.region`: Región de AWS donde están los secretos
- `logging.level.*`: Niveles de logging (DEBUG para ver detalles de AWS)
- `logging.pattern.console`: Formato de los logs

---

## Flujo de Funcionamiento Detallado

### Flujo completo de una petición

Cuando se hace: `GET http://localhost:8080/api/secrets/my-app-secrets/username`

```
1. Usuario envía HTTP Request
   ↓
2. SecretsController recibe la petición
   → Extrae: secretName="my-app-secrets", key="username"
   ↓
3. Controller llama a Service
   → secretsManagerService.getSecretValue("my-app-secrets", "username")
   ↓
4. Service llama a getSecretAsJson()
   → secretsManagerService.getSecretAsJson("my-app-secrets")
   ↓
5. Service llama a getSecret()
   → secretsManagerService.getSecret("my-app-secrets")
   ↓
6. Service construye request a AWS
   → GetSecretValueRequest → secretsManager.getSecretValue(request)
   ↓
7. AWS SDK obtiene credenciales
   → EnvironmentVariableCredentialsProvider
   → System.getenv("AWS_ACCESS_KEY_ID")
   → System.getenv("AWS_SECRET_ACCESS_KEY")
   ↓
8. AWS SDK construye petición HTTP
   → POST https://secretsmanager.us-east-1.amazonaws.com/
   → Headers: Content-Type, X-Amz-Target, X-Amz-Date
   → Body: {"SecretId": "my-app-secrets"}
   ↓
9. AWS SDK firma la petición (Signature V4)
   → Usa AWS_SECRET_ACCESS_KEY para generar firma HMAC-SHA256
   → Agrega header Authorization con la firma
   ↓
10. Envía petición HTTPS a AWS
    → DNS: secretsmanager.us-east-1.amazonaws.com
    → TLS 1.3 handshake
    → HTTP POST con petición firmada
    ↓
11. AWS valida y procesa
    → Recalcula firma para validar
    → Verifica permisos IAM
    → Busca secreto en base de datos
    ↓
12. AWS responde
    → HTTP 200 OK
    → {"SecretString": "{\"username\":\"admin\",\"password\":\"123\"}"}
    ↓
13. SDK parsea respuesta
    → GetSecretValueResult object
    ↓
14. Service extrae valor
    → ObjectMapper parsea JSON
    → Map<String, String> = {username="admin", password="123"}
    → Extrae "admin"
    ↓
15. Controller formatea respuesta
    → {"secretName": "my-app-secrets", "key": "username", "value": "admin"}
    ↓
16. Usuario recibe respuesta JSON
```

### AWS Signature Version 4 - Proceso de Firma

La autenticación AWS usa **Signature Version 4** para garantizar la seguridad sin enviar credenciales.

#### Paso 1: Crear Canonical Request

```
CanonicalRequest =
  HTTPMethod + '\n' +
  CanonicalURI + '\n' +
  CanonicalQueryString + '\n' +
  CanonicalHeaders + '\n' +
  SignedHeaders + '\n' +
  HashedPayload
```

**Ejemplo**:
```
POST
/

content-type:application/x-amz-json-1.1
host:secretsmanager.us-east-1.amazonaws.com
x-amz-date:20251101T121706Z
x-amz-target:secretsmanager.GetSecretValue

content-type;host;x-amz-date;x-amz-target
44136fa355b3678a1146ad16f7e8649e94fb4fc21fe77e8310c060f61caaff8a
```

#### Paso 2: Crear String to Sign

```
StringToSign =
  "AWS4-HMAC-SHA256" + '\n' +
  Timestamp + '\n' +
  Scope + '\n' +
  Hash(CanonicalRequest)
```

**Ejemplo**:
```
AWS4-HMAC-SHA256
20251101T121706Z
20251101/us-east-1/secretsmanager/aws4_request
e29f01e68c6ecfb4d9120c2ea9dc00e2219fddc2e4f29146bdf626703151f9f0
```

#### Paso 3: Calcular Signing Key

**AQUÍ SE USA TU AWS_SECRET_ACCESS_KEY**:

```java
// 1. Crear la signing key (derivada del secret key)
byte[] kSecret = ("AWS4" + AWS_SECRET_ACCESS_KEY).getBytes();
byte[] kDate = hmacSHA256(kSecret, "20251101");
byte[] kRegion = hmacSHA256(kDate, "us-east-1");
byte[] kService = hmacSHA256(kRegion, "secretsmanager");
byte[] kSigning = hmacSHA256(kService, "aws4_request");

// 2. Firmar el StringToSign
byte[] signature = hmacSHA256(kSigning, stringToSign);
String signatureHex = toHex(signature);
```

#### Paso 4: Agregar Authorization Header

```
Authorization: AWS4-HMAC-SHA256 
  Credential=AKIAIOSFODNN7EXAMPLE/20251101/us-east-1/secretsmanager/aws4_request,
  SignedHeaders=host;x-amz-date;x-amz-target,
  Signature=abc123def456...
```

#### Seguridad de la Firma

- ✅ `SECRET_ACCESS_KEY` nunca se envía (solo se usa para generar la firma)
- ✅ Cada petición tiene una firma única (incluye timestamp)
- ✅ La firma expira (AWS rechaza timestamps antiguos)
- ✅ Integridad garantizada (cualquier modificación invalida la firma)
- ✅ Conexión encriptada con TLS 1.3

---

## Configuración de Credenciales AWS

### Opción 1: Variables de Entorno (Recomendado para desarrollo)

#### Windows PowerShell

```powershell
# Temporal (solo para la sesión actual)
$env:AWS_ACCESS_KEY_ID="tu-access-key"
$env:AWS_SECRET_ACCESS_KEY="tu-secret-key"
$env:AWS_REGION="us-east-1"
```

#### IntelliJ IDEA

1. Run → Edit Configurations...
2. Seleccionar tu aplicación
3. En "Environment variables", agregar:
   - `AWS_ACCESS_KEY_ID=tu-access-key`
   - `AWS_SECRET_ACCESS_KEY=tu-secret-key`
   - `AWS_REGION=us-east-1`
4. Apply → OK

### Opción 2: Archivo de Credenciales

Crear archivos en `~/.aws/` (home del usuario):

**`~/.aws/credentials`**:
```ini
[default]
aws_access_key_id = TU-ACCESS-KEY
aws_secret_access_key = TU-SECRET-KEY
```

**`~/.aws/config`**:
```ini
[default]
region = us-east-1
output = json
```

### Opción 3: IAM Roles (Producción)

Si ejecutas en EC2/ECS/Lambda, usa IAM roles. No necesitas credenciales explícitas.

#### Permisos IAM Necesarios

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

### Obtención de Credenciales

1. Acceder a AWS Console: https://console.aws.amazon.com/
2. IAM → Users → Tu usuario → Security credentials
3. Access keys → Create access key
4. Seleccionar caso de uso (ej: CLI)
5. **¡IMPORTANTE!** Guardar el Secret Access Key (solo se muestra una vez)

---

## Seguridad y Buenas Prácticas

### ✅ Lo que hace bien este proyecto

1. **No hardcodea credenciales**: Usa variables de entorno o archivos de configuración
2. **Logging detallado**: Facilita el debugging
3. **Manejo robusto de errores**: Captura excepciones específicas de AWS
4. **DefaultAWSCredentialsProviderChain**: Busca credenciales en múltiples lugares
5. **Arquitectura limpia**: Controller → Service → AWS (separation of concerns)
6. **Variable de entorno para región**: Fácil de cambiar sin recompilar

### .gitignore

El archivo `.gitignore` protege credenciales:

```
# Credenciales y configuración local
.env
.aws/
application-local.properties

# Maven
target/
*.jar

# IDE
.idea/
*.iml

# Logs
*.log
```

### Recomendaciones Adicionales

1. **Nunca subas credenciales a Git**
2. **Usa diferentes credenciales para desarrollo y producción**
3. **Rota las credenciales periódicamente**
4. **Aplica principio de menor privilegio en IAM**
5. **Usa IAM roles en producción (no credenciales hardcodeadas)**
6. **Audita el acceso a secretos con CloudTrail**

---

## Guía de Uso

### Prerequisitos

- Java 17 o superior
- Maven 3.6+
- Cuenta de AWS con acceso a Secrets Manager
- Credenciales AWS configuradas

### Compilar el Proyecto

```bash
mvn clean install
```

### Ejecutar la Aplicación

#### Opción 1: Maven

```bash
mvn spring-boot:run
```

#### Opción 2: JAR

```bash
mvn clean package
java -jar target/aws-secrets-manager-app-1.0.0.jar
```

#### Opción 3: IntelliJ IDEA

- Click en el botón ▶️ Run (o Shift + F10)

### Crear un Secreto en AWS

#### Desde la Consola

1. Ir a: https://console.aws.amazon.com/secretsmanager/
2. Seleccionar región: **us-east-1**
3. Clic en **"Store a new secret"**
4. Seleccionar **"Other type of secret"**
5. Agregar pares clave-valor:
   ```
   username: admin
   password: MiPassword123
   database: mydb
   ```
6. Clic en **"Next"**
7. Nombre del secreto: `test-app-secrets`
8. Clic en **"Next"** → **"Next"** → **"Store"**

#### Desde AWS CLI

```bash
aws secretsmanager create-secret \
  --name test-app-secrets \
  --description "Secreto de prueba" \
  --secret-string '{"username":"admin","password":"MiPassword123","database":"mydb"}' \
  --region us-east-1
```

### Probar los Endpoints

#### 1. Listar todos los secretos

```bash
curl http://localhost:8080/api/secrets
```

**Respuesta esperada**:
```json
{
  "secrets": ["test-app-secrets"],
  "count": 1
}
```

#### 2. Obtener un secreto completo

```bash
curl http://localhost:8080/api/secrets/test-app-secrets
```

**Respuesta esperada**:
```json
{
  "secretName": "test-app-secrets",
  "secretValue": "{\"username\":\"admin\",\"password\":\"MiPassword123\",\"database\":\"mydb\"}"
}
```

#### 3. Obtener secreto parseado como JSON

```bash
curl http://localhost:8080/api/secrets/test-app-secrets/json
```

**Respuesta esperada**:
```json
{
  "secretName": "test-app-secrets",
  "values": {
    "username": "admin",
    "password": "MiPassword123",
    "database": "mydb"
  }
}
```

#### 4. Obtener un valor específico

```bash
curl http://localhost:8080/api/secrets/test-app-secrets/username
```

**Respuesta esperada**:
```json
{
  "secretName": "test-app-secrets",
  "key": "username",
  "value": "admin"
}
```

### Usar en tu código

```java
@Autowired
private SecretsManagerService secretsManagerService;

public void example() {
    // Obtener secreto completo
    String secret = secretsManagerService.getSecret("test-app-secrets");
    
    // Parsear como JSON
    Map<String, String> secretMap = secretsManagerService.getSecretAsJson("test-app-secrets");
    
    // Obtener valor específico
    String username = secretsManagerService.getSecretValue("test-app-secrets", "username");
    
    // Listar todos los secretos
    List<String> secrets = secretsManagerService.listSecrets();
}
```

---

## Resumen de Componentes

| Componente | Responsabilidad | Tecnología |
|------------|-----------------|------------|
| **pom.xml** | Gestión de dependencias y configuración del proyecto | Maven |
| **AwsSecretsManagerApplication** | Punto de entrada, health check automático | Spring Boot |
| **AwsSecretsManagerConfig** | Configuración del cliente AWS, manejo de credenciales | AWS SDK |
| **ObjectMapperConfig** | Configuración para parseo de JSON | Jackson |
| **SecretsManagerService** | Lógica de negocio, interacción con AWS | Spring Service |
| **SecretsController** | Endpoints REST API | Spring MVC |
| **application.properties** | Configuración de la aplicación | Spring Boot |

---

## Diagrama de Arquitectura

```
┌─────────────────────────────────────────────────────────────┐
│                        Usuario/Cliente                       │
└────────────────────┬────────────────────────────────────────┘
                     │ HTTP Request
                     ↓
┌─────────────────────────────────────────────────────────────┐
│                   SecretsController                          │
│  - GET /api/secrets                                          │
│  - GET /api/secrets/{name}                                   │
│  - GET /api/secrets/{name}/json                              │
│  - GET /api/secrets/{name}/{key}                             │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ↓ inyección de dependencia
┌─────────────────────────────────────────────────────────────┐
│                 SecretsManagerService                        │
│  - getSecret(name)                                           │
│  - getSecretAsJson(name)                                     │
│  - getSecretValue(name, key)                                 │
│  - listSecrets()                                             │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ↓ usa ObjectMapper bean
┌─────────────────────────────────────────────────────────────┐
│                  ObjectMapperConfig                          │
│  - Bean Jackson ObjectMapper                                 │
└──────────────────────────────────────────────────────────────┘
                     │
                     ↓ inyección de dependencia
┌─────────────────────────────────────────────────────────────┐
│              AWS Secrets Manager SDK                         │
│  - AWSSecretsManager client                                  │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ↓ HTTPS + Signature V4
┌─────────────────────────────────────────────────────────────┐
│                      AWS Cloud                               │
│  - Secrets Manager Service                                   │
│  - Validación de firma                                       │
│  - Verificación de permisos IAM                              │
│  - Almacenamiento de secretos                                │
└──────────────────────────────────────────────────────────────┘
                     │
                     ↓
┌─────────────────────────────────────────────────────────────┐
│              AwsSecretsManagerConfig                         │
│  - Bean AWSSecretsManager                                    │
│  - DefaultAWSCredentialsProviderChain                        │
│  - Configuración de región                                   │
└──────────────────────────────────────────────────────────────┘
                     │
                     ↓ busca credenciales
┌─────────────────────────────────────────────────────────────┐
│              Credenciales AWS (orden de búsqueda)            │
│  1. Variables de entorno (AWS_ACCESS_KEY_ID, etc.)          │
│  2. Sistema de archivos (~/.aws/credentials)                 │
│  3. IAM Roles (EC2/ECS/Lambda)                               │
└──────────────────────────────────────────────────────────────┘
```

---

## Troubleshooting

### Error: "Unable to load credentials"

**Solución**: Verifica que las credenciales estén configuradas correctamente:

```bash
# Verificar variables de entorno
echo $AWS_ACCESS_KEY_ID
echo $AWS_SECRET_ACCESS_KEY

# O en PowerShell
echo $env:AWS_ACCESS_KEY_ID
echo $env:AWS_SECRET_ACCESS_KEY
```

### Error: "Access Denied"

**Solución**: Verifica permisos IAM. El usuario necesita:
- `secretsmanager:GetSecretValue`
- `secretsmanager:ListSecrets`
- `secretsmanager:DescribeSecret`

### Error: "ResourceNotFoundException"

**Solución**: Verifica que el secreto exista y esté en la región correcta.

### Error: "Region not specified"

**Solución**: Configura la región en `application.properties` o variable de entorno `AWS_REGION`.

### Logs muy verbosos

**Solución**: Cambia el nivel de logging en `application.properties`:

```properties
logging.level.com.amazonaws=INFO  # De DEBUG a INFO
```

---

## Recursos Adicionales

- [AWS Secrets Manager Documentation](https://docs.aws.amazon.com/secretsmanager/)
- [AWS SDK for Java Documentation](https://docs.aws.amazon.com/sdk-for-java/)
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [AWS Signature Version 4 Documentation](https://docs.aws.amazon.com/general/latest/gr/signature-version-4.html)

---

## Conclusión

Este proyecto demuestra una integración completa y segura con AWS Secrets Manager, siguiendo las mejores prácticas de Spring Boot y seguridad en la nube. La arquitectura es escalable, mantenible y fácil de extender con nuevas funcionalidades.

**Características clave**:
- ✅ Integración robusta con AWS
- ✅ API REST intuitiva
- ✅ Manejo seguro de credenciales
- ✅ Logging detallado
- ✅ Arquitectura limpia
- ✅ Documentación completa

---

**Documento generado**: $(date)
**Versión del proyecto**: 1.0.0
**Autor**: AWS Secrets Manager Spring Boot Team

