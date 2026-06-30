# KobaTrust Phase 1: Architecture & Design Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Scaffold the KobaTrust microservices architecture (Tier 1 + platform services) with Spring Cloud, Keycloak authentication, Docker Compose orchestration, and service schemas aligned with rich domain model.

**Architecture:** Hybrid Tier 1 (synchronous, ACID) + platform services (config, discovery, gateway). Spring Boot 3.2.0 with Spring Cloud 2023.0.0. Maven monorepo with 9 services. R2DBC + PostgreSQL (one schema per service). Kafka for event streaming. Rich domain model layering (api/application/domain/infrastructure).

**Tech Stack:** Spring Boot 3.2.0, Spring Cloud 2023.0.0, Spring Cloud Gateway (BFF), Eureka (discovery), Config Server, R2DBC, PostgreSQL 15, Kafka 3.x, Keycloak 22.x, Docker Compose, Flyway (migrations), Testcontainers, OpenAPI/Springdoc.

**Timeline:** 2 weeks (10 working days), 1–3 developers, 8 tasks with go/no-go gate at end.

---

## File Structure Overview

```
kobatrust/ (monorepo root)
├── pom.xml                                    # Parent POM (Spring Boot 3.2.0 parent, modules)
├── platform/
│   ├── config-service/
│   │   ├── pom.xml
│   │   ├── Dockerfile
│   │   └── src/main/resources/application.yml
│   ├── discovery-service/
│   │   ├── pom.xml
│   │   ├── Dockerfile
│   │   └── src/main/resources/application.yml
│   └── gateway-service/
│       ├── pom.xml
│       ├── Dockerfile
│       └── src/main/java/tz/co/kobatrust/gateway/
│           ├── GatewayApplication.java
│           ├── config/GatewayConfig.java
│           └── filter/CorrelationIdFilter.java
├── services/
│   ├── identity-group-service/
│   │   ├── pom.xml
│   │   ├── Dockerfile
│   │   └── src/main/java/tz/co/kobatrust/identity/
│   │       ├── api/controller/MemberController.java
│   │       ├── application/usecase/CreateMemberUseCase.java
│   │       ├── domain/aggregate/Member.java
│   │       ├── domain/value/Email.java
│   │       └── infrastructure/persistence/MemberRepositoryImpl.java
│   ├── ledger-service/ (similar structure)
│   ├── loan-service/ (similar structure)
│   ├── reconciliation-service/ (similar structure)
│   ├── analytics-service/ (similar structure)
│   └── notification-service/ (similar structure)
├── deploy/
│   ├── docker-compose.yml
│   ├── docker-compose.override.yml
│   ├── .env.example
│   ├── postgres/
│   │   ├── init.sql
│   │   ├── schema-ledger.sql
│   │   ├── schema-identity.sql
│   │   └── schema-loan.sql
│   ├── keycloak/
│   │   └── realm-export.json
│   ├── elk/
│   │   └── logstash.conf
│   └── config-repo/
│       ├── application.yml
│       └── application-dev.yml
├── docs/
│   ├── adrs/
│   │   ├── ADR-001-rich-domain-model.md (done in previous session)
│   │   ├── ADR-002-service-boundaries.md
│   │   └── ADR-003-event-driven-communication.md
│   ├── domain-models/ (done in previous session)
│   ├── openapi/
│   │   ├── ledger-service-api.yaml
│   │   ├── loan-service-api.yaml
│   │   └── identity-group-service-api.yaml
│   └── c4-diagrams/
│       └── c4-model.md
└── CLAUDE.md (updated in previous session)
```

---

## Phase 1 Tasks

### Task P1-1: Maven Monorepo Scaffold

**Files:**
- Create: `pom.xml` (parent, Spring Boot 3.2.0)
- Create: `platform/config-service/pom.xml`
- Create: `platform/discovery-service/pom.xml`
- Create: `platform/gateway-service/pom.xml`
- Create: `services/{identity,ledger,loan,reconciliation,analytics,notification}-service/pom.xml`
- Create: Directory structure for all services

**Effort:** 1 day

---

#### Step 1: Verify Java 21 and Maven

```bash
java -version
# Expected: openjdk 21.0.x

mvn -version
# Expected: Apache Maven 3.9.x
```

---

#### Step 2: Create parent pom.xml

**File:** `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>tz.co.kobatrust</groupId>
    <artifactId>kobatrust-parent</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>
    <name>KobaTrust Parent</name>
    <description>Group fund management platform with reconciliation guardrails</description>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>

    <properties>
        <maven.compiler.source>21</maven.compiler.source>
        <maven.compiler.target>21</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <spring-cloud.version>2023.0.0</spring-cloud.version>
        <testcontainers.version>1.19.3</testcontainers.version>
        <springdoc-openapi.version>2.0.2</springdoc-openapi.version>
    </properties>

    <modules>
        <module>platform/config-service</module>
        <module>platform/discovery-service</module>
        <module>platform/gateway-service</module>
        <module>services/identity-group-service</module>
        <module>services/ledger-service</module>
        <module>services/loan-service</module>
        <module>services/reconciliation-service</module>
        <module>services/analytics-service</module>
        <module>services/notification-service</module>
        <module>tools/workbook-importer</module>
    </modules>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>org.testcontainers</groupId>
                <artifactId>testcontainers-bom</artifactId>
                <version>${testcontainers.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <includeSystemScope>true</includeSystemScope>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.11.0</version>
            </plugin>
        </plugins>
    </build>
</project>
```

---

#### Step 3: Create platform service POMs

**File:** `platform/config-service/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>tz.co.kobatrust</groupId>
        <artifactId>kobatrust-parent</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>config-service</artifactId>
    <name>Config Service</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-config-server</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

**File:** `platform/discovery-service/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>tz.co.kobatrust</groupId>
        <artifactId>kobatrust-parent</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>discovery-service</artifactId>
    <name>Discovery Service (Eureka)</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-server</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

**File:** `platform/gateway-service/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>tz.co.kobatrust</groupId>
        <artifactId>kobatrust-parent</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>gateway-service</artifactId>
    <name>Gateway Service (BFF)</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-gateway</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-config</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>io.micrometer</groupId>
            <artifactId>micrometer-tracing-bridge-brave</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

---

#### Step 4: Create Tier 1 service POMs (ledger-service template)

**File:** `services/ledger-service/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>tz.co.kobatrust</groupId>
        <artifactId>kobatrust-parent</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>ledger-service</artifactId>
    <name>Ledger Service</name>

    <dependencies>
        <!-- Spring Boot WebFlux (reactive) -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>

        <!-- R2DBC (reactive database) -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-r2dbc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>r2dbc-postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Spring Cloud -->
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-config</artifactId>
        </dependency>

        <!-- Security -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
        </dependency>

        <!-- Actuator & Observability -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>io.micrometer</groupId>
            <artifactId>micrometer-tracing-bridge-brave</artifactId>
        </dependency>

        <!-- OpenAPI -->
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webflux-ui</artifactId>
            <version>${springdoc-openapi.version}</version>
        </dependency>

        <!-- Kafka (event streaming) -->
        <dependency>
            <groupId>org.springframework.kafka</groupId>
            <artifactId>spring-kafka</artifactId>
        </dependency>

        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>testcontainers</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>postgresql</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>io.projectreactor</groupId>
            <artifactId>reactor-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

---

#### Step 5: Copy ledger-service POM to other Tier 1 services

For each of these files, copy `services/ledger-service/pom.xml` and update the `<artifactId>` and `<name>`:

- `services/identity-group-service/pom.xml` (artifactId: `identity-group-service`, name: `Identity & Group Service`)
- `services/loan-service/pom.xml` (artifactId: `loan-service`, name: `Loan Service`)
- `services/reconciliation-service/pom.xml` (artifactId: `reconciliation-service`, name: `Reconciliation Service`)
- `services/analytics-service/pom.xml` (artifactId: `analytics-service`, name: `Analytics Service`)
- `services/notification-service/pom.xml` (artifactId: `notification-service`, name: `Notification Service`)

---

#### Step 6: Create directory structure for all services

```bash
mkdir -p platform/{config-service,discovery-service,gateway-service}/src/main/resources
mkdir -p platform/{config-service,discovery-service,gateway-service}/src/main/java/tz/co/kobatrust/{config,discovery,gateway}
mkdir -p platform/{config-service,discovery-service,gateway-service}/src/test/java/tz/co/kobatrust/{config,discovery,gateway}

for service in identity-group-service ledger-service loan-service reconciliation-service analytics-service notification-service; do
  mkdir -p services/$service/src/main/resources
  mkdir -p services/$service/src/main/java/tz/co/kobatrust/${service%-service}/{api,application,domain,infrastructure}
  mkdir -p services/$service/src/test/java/tz/co/kobatrust/${service%-service}
done
```

---

#### Step 7: Verify build

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
mvn clean install -DskipTests
```

**Expected Output:**
```
[INFO] BUILD SUCCESS
[INFO] Total time: XX.XXXs
```

---

#### Step 8: Commit

```bash
git add pom.xml platform/ services/
git commit -m "chore: scaffold monorepo with Maven POMs (Spring Boot 3.2.0, Cloud 2023.0.0)"
```

---

### Task P1-2: Platform Service Bootstrap

**Files:**
- Create: `platform/config-service/src/main/java/tz/co/kobatrust/config/ConfigServerApplication.java`
- Create: `platform/config-service/src/main/resources/application.yml`
- Create: `platform/discovery-service/src/main/java/tz/co/kobatrust/discovery/DiscoveryServerApplication.java`
- Create: `platform/discovery-service/src/main/resources/application.yml`
- Create: `platform/gateway-service/src/main/java/tz/co/kobatrust/gateway/GatewayApplication.java`
- Create: `platform/gateway-service/src/main/resources/application.yml`

**Effort:** 1 day

---

#### Step 1: Create Config Server application

**File:** `platform/config-service/src/main/java/tz/co/kobatrust/config/ConfigServerApplication.java`

```java
package tz.co.kobatrust.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
```

**File:** `platform/config-service/src/main/resources/application.yml`

```yaml
spring:
  application:
    name: config-service
  cloud:
    config:
      server:
        git:
          uri: file:///config-repo
          search-paths: "/"
  profiles:
    active: dev

server:
  port: 8888

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: always
```

---

#### Step 2: Create Discovery Server application

**File:** `platform/discovery-service/src/main/java/tz/co/kobatrust/discovery/DiscoveryServerApplication.java`

```java
package tz.co.kobatrust.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}
```

**File:** `platform/discovery-service/src/main/resources/application.yml`

```yaml
spring:
  application:
    name: discovery-service
  profiles:
    active: dev

server:
  port: 8761

eureka:
  instance:
    hostname: localhost
  client:
    registerWithEureka: false
    fetchRegistry: false
    serviceUrl:
      defaultZone: http://${eureka.instance.hostname}:${server.port}/eureka/

management:
  endpoints:
    web:
      exposure:
        include: health,info
```

---

#### Step 3: Create Gateway (BFF) application

**File:** `platform/gateway-service/src/main/java/tz/co/kobatrust/gateway/GatewayApplication.java`

```java
package tz.co.kobatrust.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
```

**File:** `platform/gateway-service/src/main/resources/application.yml`

```yaml
spring:
  application:
    name: gateway-service
  profiles:
    active: dev
  cloud:
    gateway:
      default-filters:
        - AddResponseHeader=X-Response-Default-Msg, Default-Message
      routes:
        - id: identity-group-service
          uri: lb://identity-group-service
          predicates:
            - Path=/api/members/**,/api/groups/**,/api/roles/**
          filters:
            - StripPrefix=1
        - id: ledger-service
          uri: lb://ledger-service
          predicates:
            - Path=/api/transactions/**,/api/balance/**
          filters:
            - StripPrefix=1
        - id: loan-service
          uri: lb://loan-service
          predicates:
            - Path=/api/loans/**
          filters:
            - StripPrefix=1
        - id: reconciliation-service
          uri: lb://reconciliation-service
          predicates:
            - Path=/api/reconciliation/**,/api/variance/**
          filters:
            - StripPrefix=1
    discovery:
      client:
        simple:
          instances:
            identity-group-service:
              - uri: http://identity-group-service:8081
            ledger-service:
              - uri: http://ledger-service:8082
            loan-service:
              - uri: http://loan-service:8083
            reconciliation-service:
              - uri: http://reconciliation-service:8084

server:
  port: 8080

eureka:
  client:
    serviceUrl:
      defaultZone: http://discovery:8761/eureka/
    register-with-eureka: false

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      prometheus:
        enabled: true
```

---

#### Step 4: Test platform services build

```bash
mvn -pl platform/config-service,platform/discovery-service,platform/gateway-service clean package -DskipTests
```

**Expected Output:**
```
[INFO] BUILD SUCCESS
```

---

#### Step 5: Commit

```bash
git add platform/
git commit -m "feat: create Config, Discovery, and Gateway service applications"
```

---

### Task P1-3: Spring Cloud Config Setup

**Files:**
- Create: `deploy/config-repo/application.yml`
- Create: `deploy/config-repo/application-dev.yml`
- Create: `deploy/config-repo/application-prod.yml`

**Effort:** 0.5 day

---

#### Step 1: Create base application configuration

**File:** `deploy/config-repo/application.yml`

```yaml
spring:
  application:
    name: ${spring.application.name}
  jpa:
    show-sql: false
    hibernate:
      ddl-auto: validate
  r2dbc:
    url: ${DATABASE_URL}
    username: ${DATABASE_USER}
    password: ${DATABASE_PASSWORD}
    max-acquire-time: PT3S
    max-idle-time: PT15M
    max-create-connection-time: PT2S
    pool:
      max-size: 10
      initial-size: 5
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:kafka:29092}
    producer:
      acks: all
      retries: 3
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
    consumer:
      group-id: ${spring.application.name}
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: '*'
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER_URI}
          jwk-set-uri: ${KEYCLOAK_ISSUER_URI}/protocol/openid-connect/certs

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus,info
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      prometheus:
        enabled: true
  tracing:
    sampling:
      probability: 1.0

logging:
  level:
    root: INFO
    tz.co.kobatrust: DEBUG
    org.springframework.web: INFO
  pattern:
    json: '{"timestamp":"%d{yyyy-MM-dd HH:mm:ss}","level":"%p","logger":"%c","message":"%msg","correlation_id":"%X{traceId}"}%n'
```

---

#### Step 2: Create development configuration

**File:** `deploy/config-repo/application-dev.yml`

```yaml
spring:
  r2dbc:
    url: r2dbc:postgresql://postgres:5432/kobatrust
    username: kobatrust
    password: dev_password_123
  kafka:
    bootstrap-servers: kafka:29092
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://keycloak:8080/realms/kobatrust
          jwk-set-uri: http://keycloak:8080/realms/kobatrust/protocol/openid-connect/certs

logging:
  level:
    org.springframework.web: DEBUG
    org.springframework.security: DEBUG
    org.springframework.cloud.config: DEBUG
```

---

#### Step 3: Create production configuration

**File:** `deploy/config-repo/application-prod.yml`

```yaml
spring:
  r2dbc:
    url: ${DATABASE_URL}
    username: ${DATABASE_USER}
    password: ${DATABASE_PASSWORD}
    pool:
      max-size: 20
      initial-size: 10
      max-acquire-time: PT5S
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS}
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER_URI}
          jwk-set-uri: ${KEYCLOAK_ISSUER_URI}/protocol/openid-connect/certs

logging:
  level:
    root: WARN
    tz.co.kobatrust: INFO
```

---

#### Step 4: Commit

```bash
git add deploy/config-repo/
git commit -m "chore: add Spring Cloud Config repository (base, dev, prod)"
```

---

### Task P1-4: Keycloak Realm & Users

**Files:**
- Create: `deploy/keycloak/realm-export.json`
- Create: `docs/keycloak-setup.md`

**Effort:** 1 day

---

#### Step 1: Create Keycloak realm export

**File:** `deploy/keycloak/realm-export.json`

```json
{
  "realm": "kobatrust",
  "displayName": "KobaTrust Fund Management",
  "enabled": true,
  "accessTokenLifespan": 3600,
  "refreshTokenLifespan": 86400,
  "accessCodeLifespan": 600,
  "notBefore": 0,
  "revokeRefreshToken": false,
  "refreshTokenMaxReuse": 0,
  "actionTokenGeneratedByAdminLifespan": 43200,
  "actionTokenGeneratedByUserLifespan": 300,
  "bruteForceProtected": true,
  "permanentLockout": false,
  "maxFailureWaitSeconds": 900,
  "minimumQuickLoginWaitSeconds": 60,
  "waitIncrementSeconds": 60,
  "quickLoginCheckMilliSeconds": 1000,
  "maxDeltaTimeSeconds": 43200,
  "failureFactor": 30,
  "defaultRoles": ["user"],
  "requiredCredentials": ["password"],
  "passwordPolicy": "length(8) and specialChars(1) and upperCase(1) and digits(1) and notUsername",
  "smtpServer": {},
  "eventsEnabled": true,
  "eventsListeners": ["jboss-logging"],
  "enabledEventTypes": [
    "SEND_VERIFY_EMAIL",
    "UPDATE_TOTP",
    "REMOVE_TOTP",
    "VERIFY_EMAIL",
    "UPDATE_PASSWORD",
    "CLIENT_LOGIN",
    "CLIENT_INIT_LOGIN_ERROR",
    "SEND_IDENTITY_PROVIDER_LINK",
    "IDENTITY_PROVIDER_FIRST_LOGIN",
    "IDENTITY_PROVIDER_POST_LOGIN",
    "UPDATE_PROFILE",
    "CHANGE_PASSWORD",
    "CANCEL_LOGIN",
    "RESET_PASSWORD",
    "IDENTITY_PROVIDER_LINK_ACCOUNT",
    "PRE_ACCOUNT_CHANGE_PASSWORD_ERROR"
  ],
  "eventsExpiration": 86400,
  "adminEventsEnabled": true,
  "adminEventsDetailsEnabled": false,
  "adminEventsExpiration": 604800,
  "roles": {
    "realm": [
      {
        "name": "TREASURER",
        "description": "Can create loans, post transactions, reconcile, approve overrides",
        "composite": false,
        "clientRole": false
      },
      {
        "name": "MEMBER",
        "description": "Can view own profile and transactions, request loans",
        "composite": false,
        "clientRole": false
      },
      {
        "name": "ADMIN",
        "description": "Full access to all operations and group management",
        "composite": false,
        "clientRole": false
      }
    ]
  },
  "users": [
    {
      "username": "treasurer1",
      "enabled": true,
      "emailVerified": true,
      "firstName": "Alice",
      "lastName": "Treasurer",
      "email": "treasurer@kobatrust.local",
      "credentials": [
        {
          "type": "password",
          "value": "Treasurer123!",
          "temporary": false
        }
      ],
      "realmRoles": ["TREASURER", "user"],
      "clientRoles": {}
    },
    {
      "username": "member1",
      "enabled": true,
      "emailVerified": true,
      "firstName": "Bob",
      "lastName": "Member",
      "email": "member1@kobatrust.local",
      "credentials": [
        {
          "type": "password",
          "value": "Member123!",
          "temporary": false
        }
      ],
      "realmRoles": ["MEMBER", "user"],
      "clientRoles": {}
    },
    {
      "username": "member2",
      "enabled": true,
      "emailVerified": true,
      "firstName": "Carol",
      "lastName": "Member",
      "email": "member2@kobatrust.local",
      "credentials": [
        {
          "type": "password",
          "value": "Member123!",
          "temporary": false
        }
      ],
      "realmRoles": ["MEMBER", "user"],
      "clientRoles": {}
    },
    {
      "username": "admin",
      "enabled": true,
      "emailVerified": true,
      "firstName": "Charlie",
      "lastName": "Admin",
      "email": "admin@kobatrust.local",
      "credentials": [
        {
          "type": "password",
          "value": "Admin123!",
          "temporary": false
        }
      ],
      "realmRoles": ["ADMIN", "user"],
      "clientRoles": {}
    }
  ],
  "clients": [
    {
      "clientId": "web-frontend",
      "name": "Web Frontend Client",
      "description": "React SPA client for KobaTrust web platform",
      "enabled": true,
      "publicClient": true,
      "redirectUris": ["http://localhost:3000/*", "http://localhost:3000"],
      "webOrigins": ["http://localhost:3000"],
      "protocol": "openid-connect",
      "standardFlowEnabled": true,
      "implicitFlowEnabled": false,
      "directAccessGrantsEnabled": false
    },
    {
      "clientId": "mobile-app",
      "name": "Mobile App Client",
      "description": "React Native mobile client for KobaTrust",
      "enabled": true,
      "publicClient": true,
      "redirectUris": ["kobatrust://app", "kobatrust://app/*"],
      "protocol": "openid-connect",
      "standardFlowEnabled": true,
      "implicitFlowEnabled": false,
      "directAccessGrantsEnabled": true
    },
    {
      "clientId": "gateway-service",
      "name": "Gateway Service Client",
      "description": "Internal service account for gateway",
      "enabled": true,
      "clientAuthenticatorType": "client-secret-basic",
      "protocol": "openid-connect",
      "standardFlowEnabled": false,
      "serviceAccountsEnabled": true,
      "secret": "gateway-secret-dev-only-change-in-prod"
    }
  ]
}
```

---

#### Step 2: Create Keycloak setup documentation

**File:** `docs/keycloak-setup.md`

```markdown
# Keycloak Setup Guide

## Development (Docker Compose)

Keycloak is automatically provisioned with the realm export (`deploy/keycloak/realm-export.json`).

### Verify Import

1. Navigate to http://localhost:8080/admin/master/console
2. Login with default admin credentials (from docker-compose.yml)
3. Select "kobatrust" realm from dropdown
4. Verify:
   - 3 roles exist: TREASURER, MEMBER, ADMIN
   - 4 users exist: treasurer1, member1, member2, admin
   - 3 clients exist: web-frontend, mobile-app, gateway-service

## OAuth2 Token Flow

### For Web Frontend

```bash
# Authorization Code Flow
curl -X POST http://localhost:8080/realms/kobatrust/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=web-frontend&grant_type=password&username=member1&password=Member123!"
```

### For Gateway Service

```bash
# Client Credentials Flow
curl -X POST http://localhost:8080/realms/kobatrust/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -u gateway-service:gateway-secret-dev-only-change-in-prod \
  -d "grant_type=client_credentials"
```

## Production Considerations

- Change all passwords
- Use strong secret for gateway-service
- Configure SMTP for email verification
- Enable HTTPS/TLS
- Set up proper redirectUris for production domains
- Review security policy and MFA requirements

## Role-Based Access Control (RBAC)

| Role | Capabilities |
|------|--------------|
| **TREASURER** | Create loans, post transactions, reconcile variance, approve negative-pool overrides, view all data |
| **MEMBER** | View own profile, view own transactions, request loans, repay loans |
| **ADMIN** | Full access including user management and realm configuration |
```

---

#### Step 3: Commit

```bash
git add deploy/keycloak/ docs/keycloak-setup.md
git commit -m "chore: add Keycloak realm export and setup documentation"
```

---

### Task P1-5: Docker Compose Orchestration

**Files:**
- Create: `deploy/docker-compose.yml`
- Create: `deploy/docker-compose.override.yml`
- Create: `deploy/.env.example`
- Create: `deploy/postgres/init.sql`

**Effort:** 1 day

---

#### Step 1: Create main docker-compose file

**File:** `deploy/docker-compose.yml`

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: kobatrust
      POSTGRES_USER: kobatrust
      POSTGRES_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./postgres/init.sql:/docker-entrypoint-initdb.d/00-init.sql
      - ./postgres/schema-ledger.sql:/docker-entrypoint-initdb.d/01-schema-ledger.sql
      - ./postgres/schema-identity.sql:/docker-entrypoint-initdb.d/02-schema-identity.sql
      - ./postgres/schema-loan.sql:/docker-entrypoint-initdb.d/03-schema-loan.sql
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U kobatrust"]
      interval: 10s
      timeout: 5s
      retries: 5

  kafka:
    image: confluentinc/cp-kafka:7.5.0
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
    ports:
      - "9092:9092"
    depends_on:
      - zookeeper
    healthcheck:
      test: ["CMD-SHELL", "kafka-broker-api-versions.sh --bootstrap-server localhost:9092"]
      interval: 10s
      timeout: 5s
      retries: 5

  zookeeper:
    image: confluentinc/cp-zookeeper:7.5.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_SYNC_LIMIT: 2
      ZOOKEEPER_INIT_LIMIT: 5
    ports:
      - "2181:2181"

  keycloak:
    image: quay.io/keycloak/keycloak:22.0.0
    environment:
      KC_DB: postgres
      KC_DB_URL: jdbc:postgresql://postgres:5432/keycloak
      KC_DB_USERNAME: kobatrust
      KC_DB_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
      KEYCLOAK_ADMIN: admin
      KEYCLOAK_ADMIN_PASSWORD: ${KEYCLOAK_ADMIN_PASSWORD:-admin123}
    ports:
      - "8080:8080"
    command: start-dev --import-realm
    volumes:
      - ./keycloak/realm-export.json:/opt/keycloak/data/import/realm-export.json
    depends_on:
      postgres:
        condition: service_healthy
    healthcheck:
      test: ["CMD-SHELL", "curl -f http://localhost:8080/health/ready"]
      interval: 10s
      timeout: 5s
      retries: 5

  config-service:
    build:
      context: ../
      dockerfile: platform/config-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
    ports:
      - "8888:8888"
    volumes:
      - ./config-repo:/config-repo
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8888/actuator/health"]
      interval: 10s
      timeout: 5s
      retries: 5

  discovery:
    build:
      context: ../
      dockerfile: platform/discovery-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
    ports:
      - "8761:8761"
    depends_on:
      config-service:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8761/actuator/health"]
      interval: 10s
      timeout: 5s
      retries: 5

  gateway:
    build:
      context: ../
      dockerfile: platform/gateway-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://discovery:8761/eureka/
      DATABASE_URL: r2dbc:postgresql://postgres:5432/kobatrust
      DATABASE_USER: kobatrust
      DATABASE_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      KEYCLOAK_ISSUER_URI: http://keycloak:8080/realms/kobatrust
    ports:
      - "8080:8080"
    depends_on:
      discovery:
        condition: service_healthy
      postgres:
        condition: service_healthy
      keycloak:
        condition: service_healthy
      kafka:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 10s
      timeout: 5s
      retries: 5

  # Tier 1 Services (placeholders; will be built in subsequent tasks)
  identity-group-service:
    build:
      context: ../
      dockerfile: services/identity-group-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_APPLICATION_NAME: identity-group-service
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://discovery:8761/eureka/
      DATABASE_URL: r2dbc:postgresql://postgres:5432/kobatrust
      DATABASE_USER: kobatrust
      DATABASE_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      KEYCLOAK_ISSUER_URI: http://keycloak:8080/realms/kobatrust
    ports:
      - "8081:8081"
    depends_on:
      gateway:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8081/actuator/health"]
      interval: 15s
      timeout: 5s
      retries: 5

  ledger-service:
    build:
      context: ../
      dockerfile: services/ledger-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_APPLICATION_NAME: ledger-service
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://discovery:8761/eureka/
      DATABASE_URL: r2dbc:postgresql://postgres:5432/kobatrust
      DATABASE_USER: kobatrust
      DATABASE_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      KEYCLOAK_ISSUER_URI: http://keycloak:8080/realms/kobatrust
    ports:
      - "8082:8082"
    depends_on:
      gateway:
        condition: service_healthy

  loan-service:
    build:
      context: ../
      dockerfile: services/loan-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_APPLICATION_NAME: loan-service
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://discovery:8761/eureka/
      DATABASE_URL: r2dbc:postgresql://postgres:5432/kobatrust
      DATABASE_USER: kobatrust
      DATABASE_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      KEYCLOAK_ISSUER_URI: http://keycloak:8080/realms/kobatrust
    ports:
      - "8083:8083"
    depends_on:
      gateway:
        condition: service_healthy

  reconciliation-service:
    build:
      context: ../
      dockerfile: services/reconciliation-service/Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_APPLICATION_NAME: reconciliation-service
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://discovery:8761/eureka/
      DATABASE_URL: r2dbc:postgresql://postgres:5432/kobatrust
      DATABASE_USER: kobatrust
      DATABASE_PASSWORD: ${DATABASE_PASSWORD:-dev_password_123}
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      KEYCLOAK_ISSUER_URI: http://keycloak:8080/realms/kobatrust
    ports:
      - "8084:8084"
    depends_on:
      gateway:
        condition: service_healthy

volumes:
  postgres_data:

networks:
  default:
    name: kobatrust-network
```

---

#### Step 2: Create docker-compose override for local development

**File:** `deploy/docker-compose.override.yml`

```yaml
version: '3.8'

services:
  postgres:
    volumes:
      - ./postgres/seed-data.sql:/docker-entrypoint-initdb.d/99-seed-data.sql

  config-service:
    volumes:
      - ../pom.xml:/workspace/pom.xml
      - ../platform:/workspace/platform
    environment:
      SPRING_PROFILES_ACTIVE: dev

  discovery:
    environment:
      SPRING_PROFILES_ACTIVE: dev

  gateway:
    environment:
      SPRING_PROFILES_ACTIVE: dev

  identity-group-service:
    environment:
      SERVER_PORT: 8081

  ledger-service:
    environment:
      SERVER_PORT: 8082

  loan-service:
    environment:
      SERVER_PORT: 8083

  reconciliation-service:
    environment:
      SERVER_PORT: 8084
```

---

#### Step 3: Create environment file example

**File:** `deploy/.env.example`

```bash
# Database Configuration
DATABASE_PASSWORD=dev_password_123

# Keycloak Configuration
KEYCLOAK_ADMIN_PASSWORD=admin123

# Application Configuration
SPRING_PROFILES_ACTIVE=dev
KAFKA_BOOTSTRAP_SERVERS=kafka:29092
KEYCLOAK_ISSUER_URI=http://keycloak:8080/realms/kobatrust

# For production, set:
# DATABASE_URL=<external-database-url>
# KAFKA_BOOTSTRAP_SERVERS=<external-kafka-brokers>
# KEYCLOAK_ISSUER_URI=https://keycloak.production.com/realms/kobatrust
```

---

#### Step 4: Create PostgreSQL initialization script

**File:** `deploy/postgres/init.sql`

```sql
-- Initialize databases for each service
CREATE DATABASE ledger OWNER kobatrust;
CREATE DATABASE identity OWNER kobatrust;
CREATE DATABASE loan OWNER kobatrust;
CREATE DATABASE reconciliation OWNER kobatrust;
CREATE DATABASE analytics OWNER kobatrust;
CREATE DATABASE keycloak OWNER kobatrust;

-- All services use single 'kobatrust' database with schemas
-- Schema creation will be handled by Flyway migrations per service
```

---

#### Step 5: Create base ledger schema

**File:** `deploy/postgres/schema-ledger.sql`

```sql
\c kobatrust;

CREATE SCHEMA IF NOT EXISTS ledger;

-- Transactions table
CREATE TABLE IF NOT EXISTS ledger.transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    transaction_type VARCHAR(50) NOT NULL CHECK (transaction_type IN ('CONTRIBUTION', 'LOAN_DISBURSEMENT', 'REPAYMENT', 'INTEREST_ACCRUAL', 'PENALTY_ACCRUAL', 'RECONCILIATION_ADJ')),
    amount DECIMAL(15, 2) NOT NULL CHECK (amount > 0),
    reference_loan_id UUID,
    status VARCHAR(50) NOT NULL DEFAULT 'POSTED' CHECK (status IN ('PENDING', 'POSTED', 'REVERSED')),
    posted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    posted_by UUID,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT transactions_positive_amount CHECK (amount > 0)
);

CREATE INDEX idx_transactions_group_id ON ledger.transactions(group_id);
CREATE INDEX idx_transactions_member_id ON ledger.transactions(member_id);
CREATE INDEX idx_transactions_posted_at ON ledger.transactions(posted_at);
```

---

#### Step 6: Create base identity schema

**File:** `deploy/postgres/schema-identity.sql`

```sql
\c kobatrust;

CREATE SCHEMA IF NOT EXISTS identity;

-- Members table
CREATE TABLE IF NOT EXISTS identity.members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(20),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_members_group_id ON identity.members(group_id);
CREATE INDEX idx_members_email ON identity.members(email);

-- Groups table
CREATE TABLE IF NOT EXISTS identity.groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL UNIQUE,
    contribution_amount DECIMAL(15, 2) NOT NULL CHECK (contribution_amount > 0),
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    cycle_days INTEGER NOT NULL DEFAULT 30,
    penalty_percent_per_cycle DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Group roles table
CREATE TABLE IF NOT EXISTS identity.group_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    role VARCHAR(50) NOT NULL CHECK (role IN ('TREASURER', 'MEMBER', 'ADMIN')),
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    granted_by UUID,
    FOREIGN KEY (member_id) REFERENCES identity.members(id) ON DELETE CASCADE,
    FOREIGN KEY (group_id) REFERENCES identity.groups(id) ON DELETE CASCADE,
    UNIQUE(group_id, member_id)
);

CREATE INDEX idx_group_roles_group_id ON identity.group_roles(group_id);
CREATE INDEX idx_group_roles_member_id ON identity.group_roles(member_id);
```

---

#### Step 7: Create base loan schema

**File:** `deploy/postgres/schema-loan.sql`

```sql
\c kobatrust;

CREATE SCHEMA IF NOT EXISTS loan;

-- Loans table
CREATE TABLE IF NOT EXISTS loan.loans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    borrower_id UUID NOT NULL,
    principal_amount DECIMAL(15, 2) NOT NULL CHECK (principal_amount > 0),
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    disbursement_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'OVERDUE', 'SETTLED', 'DEFAULTED')),
    total_interest_due DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_interest_due >= 0),
    total_interest_paid DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_interest_paid >= 0),
    total_penalties_due DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_penalties_due >= 0),
    total_penalties_paid DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_penalties_paid >= 0),
    total_repaid DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_repaid >= 0),
    days_overdue INTEGER NOT NULL DEFAULT 0 CHECK (days_overdue >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_loans_group_id ON loan.loans(group_id);
CREATE INDEX idx_loans_borrower_id ON loan.loans(borrower_id);
CREATE INDEX idx_loans_status ON loan.loans(status);

-- Loan interest accruals table
CREATE TABLE IF NOT EXISTS loan.loan_interest_accruals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id UUID NOT NULL,
    cycle_start_date DATE NOT NULL,
    cycle_end_date DATE NOT NULL,
    interest_amount DECIMAL(15, 2) NOT NULL CHECK (interest_amount > 0),
    accrual_status VARCHAR(50) NOT NULL DEFAULT 'ACCRUED' CHECK (accrual_status IN ('ACCRUED', 'PAID', 'WAIVED')),
    accrued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (loan_id) REFERENCES loan.loans(id) ON DELETE CASCADE,
    UNIQUE(loan_id, cycle_start_date)
);

CREATE INDEX idx_loan_interest_accruals_loan_id ON loan.loan_interest_accruals(loan_id);
```

---

#### Step 8: Create .env file for local development

```bash
cp deploy/.env.example deploy/.env
```

---

#### Step 9: Verify Docker Compose configuration

```bash
docker-compose -f deploy/docker-compose.yml -f deploy/docker-compose.override.yml config
```

**Expected Output:** Valid YAML with all services configured

---

#### Step 10: Commit

```bash
git add deploy/
git commit -m "chore: add Docker Compose orchestration with all services and schemas"
```

---

### Task P1-6: Service Dockerfiles & Build Artifacts

**Files:**
- Create: `platform/config-service/Dockerfile`
- Create: `platform/discovery-service/Dockerfile`
- Create: `platform/gateway-service/Dockerfile`
- Create: `services/*/Dockerfile` (for all 6 Tier 1/2 services)

**Effort:** 1 day

---

#### Step 1: Create Config Service Dockerfile

**File:** `platform/config-service/Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY platform/config-service platform/config-service
RUN mvn -DskipTests clean package -pl :config-service

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/platform/config-service/target/config-service-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
EXPOSE 8888
```

---

#### Step 2: Create Discovery Service Dockerfile

**File:** `platform/discovery-service/Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY platform/discovery-service platform/discovery-service
RUN mvn -DskipTests clean package -pl :discovery-service

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/platform/discovery-service/target/discovery-service-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
EXPOSE 8761
```

---

#### Step 3: Create Gateway Service Dockerfile

**File:** `platform/gateway-service/Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY platform/gateway-service platform/gateway-service
RUN mvn -DskipTests clean package -pl :gateway-service

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/platform/gateway-service/target/gateway-service-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
EXPOSE 8080
```

---

#### Step 4: Create template Dockerfile for Tier 1 services

Create this for each of: `identity-group-service`, `ledger-service`, `loan-service`, `reconciliation-service`, `analytics-service`, `notification-service`

**File:** `services/{service-name}/Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY services/{service-name} services/{service-name}
RUN mvn -DskipTests clean package -pl :{service-name}

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/services/{service-name}/target/{service-name}-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
EXPOSE 8081
```

(Note: For each service, replace `{service-name}` with actual name and adjust port: identity-group=8081, ledger=8082, loan=8083, reconciliation=8084, analytics=8085, notification=8086)

---

#### Step 5: Verify all Dockerfiles are created

```bash
find platform services -name "Dockerfile" | wc -l
# Expected output: 9 (3 platform + 6 services)
```

---

#### Step 6: Commit

```bash
git add platform/*/Dockerfile services/*/Dockerfile
git commit -m "chore: add Dockerfiles for all services (multi-stage builds)"
```

---

### Task P1-7: Database Migrations & Flyway Setup

**Files:**
- Create: `services/ledger-service/src/main/resources/db/migration/V1__init_ledger_schema.sql`
- Create: `services/identity-group-service/src/main/resources/db/migration/V1__init_identity_schema.sql`
- Create: `services/loan-service/src/main/resources/db/migration/V1__init_loan_schema.sql`
- Create: `services/reconciliation-service/src/main/resources/db/migration/V1__init_reconciliation_schema.sql`
- Create: `services/*/src/main/resources/application.yml` (with Flyway config)

**Effort:** 1 day

---

#### Step 1: Add Flyway dependency to parent POM

Update `pom.xml` to add Flyway dependency in `dependencyManagement`:

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
    <version>9.22.3</version>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
    <version>9.22.3</version>
</dependency>
```

Add to Tier 1 service POMs in `dependencies`:

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```

---

#### Step 2: Create Ledger Service Flyway migration

**File:** `services/ledger-service/src/main/resources/db/migration/V1__init_ledger_schema.sql`

```sql
CREATE SCHEMA IF NOT EXISTS ledger;

CREATE TABLE ledger.transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    transaction_type VARCHAR(50) NOT NULL,
    amount DECIMAL(15, 2) NOT NULL,
    reference_loan_id UUID,
    status VARCHAR(50) NOT NULL DEFAULT 'POSTED',
    posted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    posted_by UUID,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT transactions_positive_amount CHECK (amount > 0),
    CONSTRAINT valid_transaction_type CHECK (transaction_type IN ('CONTRIBUTION', 'LOAN_DISBURSEMENT', 'REPAYMENT', 'INTEREST_ACCRUAL', 'PENALTY_ACCRUAL', 'RECONCILIATION_ADJ')),
    CONSTRAINT valid_status CHECK (status IN ('PENDING', 'POSTED', 'REVERSED'))
);

CREATE INDEX idx_transactions_group_id ON ledger.transactions(group_id);
CREATE INDEX idx_transactions_member_id ON ledger.transactions(member_id);
CREATE INDEX idx_transactions_posted_at ON ledger.transactions(posted_at);

CREATE TABLE ledger.running_balance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL UNIQUE,
    as_of_date DATE NOT NULL,
    pool_balance DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_contributions DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_loans_disbursed DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_repayments DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_interest_accrued DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_penalties_accrued DECIMAL(15, 2) NOT NULL DEFAULT 0,
    computed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_running_balance_group_id ON ledger.running_balance(group_id);
```

---

#### Step 3: Create Identity-Group Service Flyway migration

**File:** `services/identity-group-service/src/main/resources/db/migration/V1__init_identity_schema.sql`

```sql
CREATE SCHEMA IF NOT EXISTS identity;

CREATE TABLE identity.groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL UNIQUE,
    contribution_amount DECIMAL(15, 2) NOT NULL,
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    cycle_days INTEGER NOT NULL DEFAULT 30,
    penalty_percent_per_cycle DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_contribution CHECK (contribution_amount > 0),
    CONSTRAINT valid_interest_rate CHECK (interest_rate_percent >= 0 AND interest_rate_percent <= 100),
    CONSTRAINT positive_cycle_days CHECK (cycle_days > 0)
);

CREATE TABLE identity.members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES identity.groups(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(20),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_status CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE INDEX idx_members_group_id ON identity.members(group_id);
CREATE INDEX idx_members_email ON identity.members(email);

CREATE TABLE identity.group_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES identity.groups(id) ON DELETE CASCADE,
    member_id UUID NOT NULL REFERENCES identity.members(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    granted_by UUID,
    CONSTRAINT valid_role CHECK (role IN ('TREASURER', 'MEMBER', 'ADMIN')),
    UNIQUE(group_id, member_id)
);

CREATE INDEX idx_group_roles_group_id ON identity.group_roles(group_id);
CREATE INDEX idx_group_roles_member_id ON identity.group_roles(member_id);
```

---

#### Step 4: Create Loan Service Flyway migration

**File:** `services/loan-service/src/main/resources/db/migration/V1__init_loan_schema.sql`

```sql
CREATE SCHEMA IF NOT EXISTS loan;

CREATE TABLE loan.loans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    borrower_id UUID NOT NULL,
    principal_amount DECIMAL(15, 2) NOT NULL,
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    disbursement_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    total_interest_due DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_interest_paid DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_penalties_due DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_penalties_paid DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_repaid DECIMAL(15, 2) NOT NULL DEFAULT 0,
    days_overdue INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_principal CHECK (principal_amount > 0),
    CONSTRAINT valid_status CHECK (status IN ('ACTIVE', 'OVERDUE', 'SETTLED', 'DEFAULTED')),
    CONSTRAINT non_negative_amounts CHECK (total_interest_due >= 0 AND total_interest_paid >= 0 AND total_penalties_due >= 0 AND total_penalties_paid >= 0 AND total_repaid >= 0),
    CONSTRAINT non_negative_days_overdue CHECK (days_overdue >= 0)
);

CREATE INDEX idx_loans_group_id ON loan.loans(group_id);
CREATE INDEX idx_loans_borrower_id ON loan.loans(borrower_id);
CREATE INDEX idx_loans_status ON loan.loans(status);

CREATE TABLE loan.loan_interest_accruals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id UUID NOT NULL REFERENCES loan.loans(id) ON DELETE CASCADE,
    cycle_start_date DATE NOT NULL,
    cycle_end_date DATE NOT NULL,
    interest_amount DECIMAL(15, 2) NOT NULL,
    accrual_status VARCHAR(50) NOT NULL DEFAULT 'ACCRUED',
    accrued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_interest CHECK (interest_amount > 0),
    CONSTRAINT valid_accrual_status CHECK (accrual_status IN ('ACCRUED', 'PAID', 'WAIVED')),
    UNIQUE(loan_id, cycle_start_date)
);

CREATE INDEX idx_loan_interest_accruals_loan_id ON loan.loan_interest_accruals(loan_id);
```

---

#### Step 5: Create Reconciliation Service Flyway migration

**File:** `services/reconciliation-service/src/main/resources/db/migration/V1__init_reconciliation_schema.sql`

```sql
CREATE SCHEMA IF NOT EXISTS reconciliation;

CREATE TABLE reconciliation.reconciliation_cycles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    m_koba_balance DECIMAL(15, 2) NOT NULL,
    book_balance DECIMAL(15, 2) NOT NULL,
    variance DECIMAL(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'UNRESOLVED',
    resolved_at TIMESTAMP,
    resolved_by UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_status CHECK (status IN ('UNRESOLVED', 'RESOLVED', 'OVERRIDDEN'))
);

CREATE INDEX idx_reconciliation_cycles_group_id ON reconciliation.reconciliation_cycles(group_id);
CREATE INDEX idx_reconciliation_cycles_status ON reconciliation.reconciliation_cycles(status);

CREATE TABLE reconciliation.approved_overrides (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reconciliation_cycle_id UUID NOT NULL REFERENCES reconciliation.reconciliation_cycles(id) ON DELETE CASCADE,
    override_type VARCHAR(50) NOT NULL,
    approver_id UUID NOT NULL,
    reason TEXT NOT NULL,
    transaction_id UUID,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_override_type CHECK (override_type IN ('NEGATIVE_POOL_DISBURSEMENT', 'VARIANCE_WAIVER'))
);

CREATE INDEX idx_approved_overrides_cycle_id ON reconciliation.approved_overrides(reconciliation_cycle_id);
CREATE INDEX idx_approved_overrides_transaction_id ON reconciliation.approved_overrides(transaction_id);
```

---

#### Step 6: Create application.yml for each Tier 1 service

For each service, create `services/{service-name}/src/main/resources/application.yml`:

**Example for ledger-service:**

```yaml
spring:
  application:
    name: ledger-service
  profiles:
    active: dev
  jpa:
    hibernate:
      ddl-auto: validate
  r2dbc:
    url: r2dbc:postgresql://localhost:5432/kobatrust
    username: kobatrust
    password: dev_password_123
  flyway:
    locations: classpath:db/migration
    baseline-on-migrate: true

server:
  port: 8082
  servlet:
    context-path: /api

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
  endpoint:
    health:
      show-details: always

logging:
  level:
    root: INFO
    tz.co.kobatrust: DEBUG
```

(Repeat for each service, adjusting port: 8081, 8082, 8083, 8084, 8085, 8086)

---

#### Step 7: Commit

```bash
git add services/*/src/main/resources/db/migration/
git add services/*/src/main/resources/application.yml
git add pom.xml
git commit -m "chore: add Flyway migrations and Springapplication configs for all Tier 1 services"
```

---

### Task P1-8: OpenAPI Contracts & Architecture Documentation

**Files:**
- Create: `docs/openapi/ledger-service-api.yaml`
- Create: `docs/openapi/loan-service-api.yaml`
- Create: `docs/openapi/identity-group-service-api.yaml`
- Create: `docs/adrs/ADR-002-service-boundaries.md`
- Create: `docs/adrs/ADR-003-event-driven-communication.md`
- Create: `docs/c4-diagrams/c4-model.md`

**Effort:** 1 day

---

#### Step 1: Create Ledger Service OpenAPI contract

**File:** `docs/openapi/ledger-service-api.yaml`

```yaml
openapi: 3.0.0
info:
  title: Ledger Service API
  description: Transaction journal and running balance (system of record)
  version: 1.0.0
  contact:
    name: KobaTrust Team

servers:
  - url: http://localhost:8080/api
    description: Local development (via gateway)
  - url: http://ledger-service:8082/api
    description: Direct service access

paths:
  /transactions:
    post:
      summary: Post a transaction
      operationId: postTransaction
      tags:
        - Transactions
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/PostTransactionRequest'
      responses:
        '201':
          description: Transaction posted successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/TransactionResponse'
        '409':
          description: Variance unresolved (guardrail blocked)
        '422':
          description: Negative pool disbursement (guardrail blocked)
    get:
      summary: List transactions
      operationId: getTransactions
      tags:
        - Transactions
      parameters:
        - name: memberId
          in: query
          schema:
            type: string
            format: uuid
        - name: type
          in: query
          schema:
            type: string
            enum: [CONTRIBUTION, LOAN_DISBURSEMENT, REPAYMENT, INTEREST_ACCRUAL, PENALTY_ACCRUAL, RECONCILIATION_ADJ]
      responses:
        '200':
          description: List of transactions
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/TransactionResponse'

  /balance:
    get:
      summary: Get current running balance
      operationId: getBalance
      tags:
        - Balance
      responses:
        '200':
          description: Running balance
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/BalanceResponse'

  /variance:
    get:
      summary: Get current book-vs-bank variance
      operationId: getVariance
      tags:
        - Variance
      responses:
        '200':
          description: Variance information
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/VarianceResponse'

components:
  schemas:
    PostTransactionRequest:
      type: object
      required:
        - groupId
        - memberId
        - type
        - amount
        - postedAt
      properties:
        groupId:
          type: string
          format: uuid
        memberId:
          type: string
          format: uuid
        type:
          type: string
          enum: [CONTRIBUTION, LOAN_DISBURSEMENT, REPAYMENT, INTEREST_ACCRUAL, PENALTY_ACCRUAL, RECONCILIATION_ADJ]
        amount:
          type: number
          format: decimal
          example: 50000.00
        referenceLoanId:
          type: string
          format: uuid
        notes:
          type: string

    TransactionResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        groupId:
          type: string
          format: uuid
        memberId:
          type: string
          format: uuid
        type:
          type: string
        amount:
          type: number
          format: decimal
        status:
          type: string
          enum: [PENDING, POSTED, REVERSED]
        postedAt:
          type: string
          format: date-time

    BalanceResponse:
      type: object
      properties:
        groupId:
          type: string
          format: uuid
        poolBalance:
          type: number
          format: decimal
        totalContributions:
          type: number
          format: decimal
        totalLoansDisbursed:
          type: number
          format: decimal
        totalRepayments:
          type: number
          format: decimal
        totalInterestAccrued:
          type: number
          format: decimal
        totalPenaltiesAccrued:
          type: number
          format: decimal

    VarianceResponse:
      type: object
      properties:
        cycleId:
          type: string
          format: uuid
        groupId:
          type: string
          format: uuid
        bookBalance:
          type: number
          format: decimal
        mKobaBalance:
          type: number
          format: decimal
        variance:
          type: number
          format: decimal
        status:
          type: string
          enum: [UNRESOLVED, RESOLVED, OVERRIDDEN]
        resolvedAt:
          type: string
          format: date-time
```

---

#### Step 2: Create Loan Service OpenAPI contract

**File:** `docs/openapi/loan-service-api.yaml`

```yaml
openapi: 3.0.0
info:
  title: Loan Service API
  description: Loan register, interest accrual, penalties, ageing
  version: 1.0.0

servers:
  - url: http://localhost:8080/api
    description: Local development (via gateway)
  - url: http://loan-service:8083/api
    description: Direct service access

paths:
  /loans:
    post:
      summary: Create a new loan
      operationId: createLoan
      tags:
        - Loans
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateLoanRequest'
      responses:
        '201':
          description: Loan created
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/LoanResponse'
    get:
      summary: List loans
      operationId: listLoans
      tags:
        - Loans
      parameters:
        - name: status
          in: query
          schema:
            type: string
            enum: [ACTIVE, OVERDUE, SETTLED, DEFAULTED]
      responses:
        '200':
          description: List of loans
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/LoanResponse'

  /loans/{loanId}:
    get:
      summary: Get loan details
      operationId: getLoan
      tags:
        - Loans
      parameters:
        - name: loanId
          in: path
          required: true
          schema:
            type: string
            format: uuid
      responses:
        '200':
          description: Loan details
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/LoanDetailResponse'

  /loans/{loanId}/repay:
    patch:
      summary: Record repayment
      operationId: recordRepayment
      tags:
        - Loans
      parameters:
        - name: loanId
          in: path
          required: true
          schema:
            type: string
            format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/RepaymentRequest'
      responses:
        '200':
          description: Repayment recorded

components:
  schemas:
    CreateLoanRequest:
      type: object
      required:
        - borrowerId
        - groupId
        - principal
        - disbursementDate
        - endDate
      properties:
        borrowerId:
          type: string
          format: uuid
        groupId:
          type: string
          format: uuid
        principal:
          type: number
          format: decimal
        disbursementDate:
          type: string
          format: date
        endDate:
          type: string
          format: date

    LoanResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        borrowerId:
          type: string
          format: uuid
        principal:
          type: number
          format: decimal
        status:
          type: string
          enum: [ACTIVE, OVERDUE, SETTLED, DEFAULTED]
        disbursementDate:
          type: string
          format: date
        endDate:
          type: string
          format: date

    LoanDetailResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        borrowerId:
          type: string
          format: uuid
        principal:
          type: number
          format: decimal
        status:
          type: string
        totalInterestDue:
          type: number
          format: decimal
        totalInterestPaid:
          type: number
          format: decimal
        totalPenaltiesDue:
          type: number
          format: decimal
        totalPenaltiesPaid:
          type: number
          format: decimal
        daysOverdue:
          type: integer

    RepaymentRequest:
      type: object
      required:
        - amount
        - repaidAt
      properties:
        amount:
          type: number
          format: decimal
        repaidAt:
          type: string
          format: date
```

---

#### Step 3: Create Identity-Group Service OpenAPI contract

**File:** `docs/openapi/identity-group-service-api.yaml`

```yaml
openapi: 3.0.0
info:
  title: Identity & Group Service API
  description: Members, groups, roles, and rules management
  version: 1.0.0

servers:
  - url: http://localhost:8080/api
    description: Local development (via gateway)
  - url: http://identity-group-service:8081/api
    description: Direct service access

paths:
  /members:
    post:
      summary: Create a new member
      operationId: createMember
      tags:
        - Members
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateMemberRequest'
      responses:
        '201':
          description: Member created
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/MemberResponse'
    get:
      summary: List members
      operationId: listMembers
      tags:
        - Members
      responses:
        '200':
          description: List of members
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/MemberResponse'

  /groups:
    post:
      summary: Create a new group
      operationId: createGroup
      tags:
        - Groups
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateGroupRequest'
      responses:
        '201':
          description: Group created
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/GroupResponse'

  /groups/{groupId}/rules:
    post:
      summary: Update group rules
      operationId: updateGroupRules
      tags:
        - Groups
      parameters:
        - name: groupId
          in: path
          required: true
          schema:
            type: string
            format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpdateGroupRulesRequest'
      responses:
        '200':
          description: Rules updated

components:
  schemas:
    CreateMemberRequest:
      type: object
      required:
        - groupId
        - name
        - email
      properties:
        groupId:
          type: string
          format: uuid
        name:
          type: string
        email:
          type: string
          format: email
        phone:
          type: string

    MemberResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        groupId:
          type: string
          format: uuid
        name:
          type: string
        email:
          type: string
        status:
          type: string
          enum: [ACTIVE, SUSPENDED]

    CreateGroupRequest:
      type: object
      required:
        - name
        - contributionAmount
      properties:
        name:
          type: string
        contributionAmount:
          type: number
          format: decimal

    GroupResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        name:
          type: string
        contributionAmount:
          type: number
          format: decimal
        interestRatePercent:
          type: number
        cycleDays:
          type: integer

    UpdateGroupRulesRequest:
      type: object
      properties:
        interestRatePercent:
          type: number
        cycleDays:
          type: integer
        penaltyPercentPerCycle:
          type: number
```

---

#### Step 4: Create ADR-002 (Service Boundaries)

**File:** `docs/adrs/ADR-002-service-boundaries.md`

```markdown
# ADR-002: Microservice Boundaries

**Date:** 2026-06-29  
**Status:** Accepted  
**Context:** KobaTrust is a hybrid Tier 1 (synchronous) + Tier 2 (async) system. Tier 1 services enforce reconciliation guardrails; Tier 2 services compute analytics.

**Decision:**

### Tier 1: Core Synchronous Services (ACID, Strong Consistency)

Each aggregate root owns a schema + service boundary:

1. **identity-group-service** — Members, groups, roles, group rules
   - Aggregate: Member, Group, GroupRole
   - Responsibility: Member management, RBAC, group rules enforcement
   - Dependencies: None (no inter-service calls)
   - Schema: `identity` (3 tables: members, groups, group_roles)

2. **ledger-service** — Transaction journal (system of record)
   - Aggregate: Transaction, RunningBalance
   - Responsibility: Post transactions, compute running balance, emit events
   - Dependencies: Calls reconciliation-service to check variance + negative pool
   - Schema: `ledger` (2 tables: transactions, running_balance)

3. **loan-service** — Loan register, interest, penalties
   - Aggregate: Loan
   - Responsibility: Loan lifecycle, interest accrual, penalties
   - Dependencies: Calls reconciliation-service for negative pool checks
   - Schema: `loan` (2 tables: loans, loan_interest_accruals)

4. **reconciliation-service** — Variance enforcement (THE GUARDRAIL)
   - Aggregate: ReconciliationCycle, ApprovedOverride
   - Responsibility: Enforce variance = 0, reject negative disbursements (guarddrails)
   - Dependencies: Called by ledger-service, loan-service
   - Schema: `reconciliation` (2 tables: reconciliation_cycles, approved_overrides)

### Tier 2: Async Read Services (Eventually Consistent, Denormalized)

1. **analytics-service** — Dashboard, reports, attribution
   - Consumed events: TransactionPosted, LoanStatusChanged, InterestAccrued
   - Responsibility: Per-member summary, arrears, ageing, pipeline
   - Dependencies: Reads from denormalized tables updated by event handlers

2. **notification-service** — Alerts, push, email
   - Consumed events: LoanStatusChanged (overdue), VarianceResolved
   - Responsibility: Send due/overdue alerts, reconciliation notifications

### Platform Services

1. **gateway-service** — API Gateway (BFF), OAuth2 relay, routing
2. **config-service** — Spring Cloud Config Server (12-factor)
3. **discovery-service** — Eureka (service registration/discovery)

---

## Rationale

**Why separate services?**
- Reconciliation (variance, negative pool) is a cross-cutting guardrail; centralizing in reconciliation-service reduces coupling
- Ledger (transaction journal) is append-only; isolating makes audit trail clear
- Loans have complex state machine (ACTIVE → OVERDUE → SETTLED); separate service allows focused domain logic
- Analytics can lag; async Tier 2 avoids impacting Tier 1 writes

**Why not separate per-member?**
- Would fragment ledger entries; breaks audit trail
- Reconciliation requires group-wide view of variance

**Why async Tier 2?**
- Analytics (dashboards, reports) don't affect writes
- Event-driven allows rebuilding from history
- Eventual consistency acceptable for read views

---

## Trade-offs

| Aspect | Benefit | Cost |
|--------|---------|------|
| Separate reconciliation-service | Single source of truth for guardrails | Extra network hop for every write |
| Async Tier 2 | Decouples analytics from core writes | Eventual consistency (reports lag) |
| One schema per service | Isolation, clear boundaries | Can't easily join across services |

---

## References

- `/docs/domain-models/DOMAIN-MODELS.md` — Aggregate definitions per service
- `/docs/openapi/` — API contracts for each service
```

---

#### Step 5: Create ADR-003 (Event-Driven Communication)

**File:** `docs/adrs/ADR-003-event-driven-communication.md`

```markdown
# ADR-003: Event-Driven Communication (Tier 1 → Tier 2)

**Date:** 2026-06-29  
**Status:** Accepted  
**Context:** KobaTrust has Tier 1 (writes) and Tier 2 (reads). Tier 1 must not wait for Tier 2.

**Decision:** Use event streaming (Kafka) for Tier 1 → Tier 2 communication. Tier 1 services emit domain events after state change; Tier 2 services consume asynchronously.

### Event Topics

| Topic | Emitted By | Consumed By | Event Schema |
|-------|-----------|-------------|--------------|
| `ledger.transaction.posted` | ledger-service | analytics-service, notification-service | `{ transactionId, groupId, memberId, amount, type, postedAt }` |
| `loan.status.changed` | loan-service | analytics-service, notification-service | `{ loanId, groupId, borrowerId, oldStatus, newStatus, effectiveDate }` |
| `loan.interest.accrued` | loan-service | ledger-service | `{ loanId, borrowerId, cycleStart, cycleEnd, interestAmount }` |
| `loan.penalty.accrued` | loan-service | ledger-service | `{ loanId, borrowerId, penaltyAmount }` |
| `reconciliation.resolved` | reconciliation-service | analytics-service, notification-service | `{ cycleId, groupId, variance, status, resolvedAt }` |

### Event Publishing Flow

```
Tier 1 Write (ledger-service)
  ↓
Domain Logic (Loan.accrueInterest())
  ↓
Emit Event (loan.interest.accrued)
  ↓
Save to Database (Repository.save())
  ↓
Publish to Kafka
  ↓
Tier 2 Consumer (analytics-service)
  ↓
Update Denormalized View
```

### Event Resilience

- **At-least-once delivery:** Kafka default; Tier 2 must be idempotent
- **Dead-letter topic:** Failed events → `dlq.{topic}` for manual intervention
- **Event versioning:** Events include `version` field; Tier 2 handles old versions gracefully

---

## Rationale

**Why Kafka over RabbitMQ?**
- Replay capability (rebuild Tier 2 from history)
- Log-like semantics (append-only)
- Better for multi-consumer scenarios

**Why events over service calls?**
- Tier 1 doesn't wait for Tier 2 (high availability)
- Loose coupling (Tier 2 can be offline)
- Natural audit trail (event log)

---

## Trade-offs

| Aspect | Benefit | Cost |
|--------|---------|------|
| Async communication | Fast writes, decoupling | Eventual consistency (lag in reads) |
| Event versioning | Forward compatibility | Complex versioning logic |
| Replay capability | Rebuild without code change | Requires idempotent handlers |

---

## References

- Kafka broker in docker-compose.yml (topic provisioning in deploy/elk/logstash.conf)
```

---

#### Step 6: Create C4 Model documentation

**File:** `docs/c4-diagrams/c4-model.md`

```markdown
# KobaTrust C4 Architecture Model

## Level 1: System Context

```
┌──────────────────────────────────────────────┐
│           External Systems                    │
│  ┌──────────────┐        ┌────────────────┐  │
│  │  M-Koba      │        │  Keycloak      │  │
│  │ (M-Pesa)     │        │  (Auth)        │  │
│  └──────────────┘        └────────────────┘  │
└────────────┬──────────────────┬───────────────┘
             │                  │
┌────────────┴──────────────────┴───────────────┐
│         KobaTrust Platform                     │
│  ┌────────────────────────────────────────┐   │
│  │  Web Browser (React)                    │   │
│  │  Mobile App (React Native)              │   │
│  └─────────────────┬──────────────────────┘   │
│                    │                          │
│  ┌────────────────▼──────────────────────┐   │
│  │  Gateway Service (BFF)                │   │
│  │  OAuth2 relay, routing, resilience    │   │
│  └─────────────────┬──────────────────────┘   │
│                    │                          │
│  ┌────────────────▼──────────────────────┐   │
│  │  Tier 1: Core Microservices           │   │
│  │  (ACID, strong consistency)            │   │
│  └────────────────────────────────────────┘   │
│                                               │
│  ┌────────────────────────────────────────┐   │
│  │  Tier 2: Analytics Read Services       │   │
│  │  (Async, eventually consistent)         │   │
│  └────────────────────────────────────────┘   │
└────────────────────────────────────────────────┘
```

## Level 2: Container Diagram

```
Web/Mobile (Client)
       │
       ├─→ [Gateway Service:8080]
       │   OAuth2 relay, rate limiting, routing
       │
       ├─→ [Config Service:8888] (pulls config)
       │
       └─→ [Discovery Service:8761] (Eureka)

Tier 1 Services (ACID):
  [Identity-Group Service:8081]
  [Ledger Service:8082]
  [Loan Service:8083]
  [Reconciliation Service:8084]
  │
  └─→ [PostgreSQL:5432] (1 database, 1 schema per service)

Tier 2 Services (Async):
  [Analytics Service:8085]
  [Notification Service:8086]
  │
  └─→ [Kafka:9092] (event streaming)
  │
  └─→ [PostgreSQL] (denormalized views)

Auth:
  [Keycloak:8080] (OIDC realm, TREASURER/MEMBER/ADMIN roles)
```

## Level 3: Tier 1 Service Components

### Identity-Group Service

```
API Controller (createMember, listGroups)
       │
       ▼
Application Use Cases (CreateMemberUseCase, AssignRoleUseCase)
       │
       ▼
Domain Aggregates (Member, Group, GroupRole)
       │
       ▼
Repositories (MemberRepository, GroupRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
```

### Ledger Service (System of Record)

```
API Controller (postTransaction, getBalance, getVariance)
       │
       ▼
Application Use Cases
  - PostTransactionUseCase (checks reconciliation guardrails)
  - GetBalanceUseCase
       │
       ▼
Domain Aggregates (Transaction, RunningBalance)
       │
       ▼
Service Dependencies
  - ReconciliationService (checkVariance, checkNegativePool)
       │
       ▼
Repositories (TransactionRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
       │
       ▼
Event Publisher (Kafka) → analytics-service, notification-service
```

### Loan Service

```
API Controller (createLoan, recordRepayment, accrueInterest)
       │
       ▼
Application Use Cases (CreateLoanUseCase, AccrueInterestUseCase)
       │
       ▼
Domain Aggregates (Loan with interest accrual, penalty logic)
       │
       ▼
Service Dependencies
  - ReconciliationService (checkNegativePool for disbursements)
  - InterestCalculationService (domain service, stateless)
       │
       ▼
Repositories (LoanRepository, InterestAccrualRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
       │
       ▼
Event Publisher (Kafka) → ledger-service (for interest/penalty posting)
                        → analytics-service, notification-service
```

### Reconciliation Service (Guardrail)

```
API Endpoints (sync reconciliation, check variance, approve override)
       │
       ▼
Domain Aggregates (ReconciliationCycle, ApprovedOverride)
       │
       ▼
Repositories (CycleRepository, OverrideRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
       │
       ▼
Called by: ledger-service, loan-service (before writes)
Publishes events to: analytics-service, notification-service
```

## Level 4: Dependency Matrix

| Service | Depends On | Called By |
|---------|-----------|-----------|
| identity-group-service | none | gateway (role assignment) |
| ledger-service | reconciliation-service | gateway |
| loan-service | reconciliation-service | gateway |
| reconciliation-service | none | ledger-service, loan-service |
| analytics-service | [Kafka events] | (no sync calls) |
| notification-service | [Kafka events] | (no sync calls) |
| gateway | all services | web/mobile |
```

---

#### Step 7: Commit

```bash
git add docs/openapi/ docs/adrs/ADR-002* docs/adrs/ADR-003* docs/c4-diagrams/
git commit -m "docs: add OpenAPI contracts and Phase 1 architecture ADRs (service boundaries, event-driven)"
```

---

## Phase 1 Summary & Go/No-Go Gate

**Deliverables Completed:**
- ✅ P1-1: Maven monorepo scaffold (1 parent + 9 services)
- ✅ P1-2: Platform services (Config, Discovery, Gateway)
- ✅ P1-3: Spring Cloud Config (base, dev, prod)
- ✅ P1-4: Keycloak realm + users + RBAC
- ✅ P1-5: Docker Compose orchestration (all services + dependencies)
- ✅ P1-6: Dockerfiles (multi-stage builds)
- ✅ P1-7: Flyway migrations + application.yml per service
- ✅ P1-8: OpenAPI contracts + ADRs + C4 model

**Quality Gates:**
- [ ] Build succeeds: `mvn clean install -DskipTests`
- [ ] Docker Compose brings up all services: `docker-compose up -d`
- [ ] Keycloak accessible: `curl http://localhost:8080/admin/master/console`
- [ ] Gateway accessible: `curl http://localhost:8080/actuator/health`
- [ ] All ADRs reviewed and approved

**GO/NO-GO Decision:** Pending code review by TREASURER and architecture team.

**Next Steps (Phase 2):**
- Implement Tier 1 service skeletons (domain aggregates + repositories)
- Create use case stubs with guardrail checks
- Build integration tests with Testcontainers
- Deploy to local Docker Compose for smoke testing
