# SmartCity360 — Technical Guidance & Architecture Manual

This document provides a comprehensive, beginner-friendly technical guide to the design, architectural patterns, and code implementation of the **SmartCity360** platform.

---

## Part A: Dynamic Security Wrappers for Data Streams (Decorator Pattern)

### 1. Overview & Problem Context

In a modern smart city, thousands of smart energy meters continuously transmit real-time telemetry (such as kilowatt-hours, line voltage, electrical current, power factor, and timestamps) to central municipal monitoring systems.

Different transmission environments and municipal policies require different data handling and security protections:
* **Low-Bandwidth Channels (IoT / 4G / LoRaWAN):** Require **GZIP compression** to minimize data size and network costs.
* **Public or Untrusted Networks:** Require **AES-128 encryption** to prevent eavesdropping and safeguard sensitive grid telemetry.
* **Strict Municipal Access Boundaries:** Require **cryptographic authentication token verification** to ensure that unauthorized or rogue meters cannot spoof energy readings.
* **Internal Test Networks:** Require direct ingestion without security overhead.

#### Why the Decorator Pattern?
If we attempted to solve this using standard inheritance, we would face **combinatorial class explosion** ($2^N$ subclasses):
* `BaseStream`
* `CompressedStream`
* `EncryptedStream`
* `AuthenticatedStream`
* `CompressedAndEncryptedStream`
* `AuthenticatedAndCompressedStream`
* `AuthenticatedAndEncryptedStream`
* `AuthenticatedAndCompressedAndEncryptedStream`

Adding a fourth requirement (e.g., CRC checksums) would double the class count to 16.

The **Decorator Pattern** (Gang of Four Structural Pattern) solves this cleanly:
1. Every stream implements a single common interface ([`DataStream`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/DataStream.java)).
2. The core concrete component ([`BaseEnergyMeterStream`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/BaseEnergyMeterStream.java)) manages the raw telemetry buffer.
3. An abstract decorator ([`DataStreamDecorator`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/DataStreamDecorator.java)) maintains a reference to a wrapped `DataStream`.
4. Concrete decorators ([`AuthenticationDecorator`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/AuthenticationDecorator.java), [`CompressionDecorator`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/CompressionDecorator.java), [`EncryptionDecorator`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EncryptionDecorator.java)) intercept read and write operations to add authentication, compression, or encryption dynamically at runtime.

---

### 2. Architecture & Class Diagram

```mermaid
classDiagram
    direction TB
    class DataStream {
        <<interface>>
        +readStream() String
        +writeStream(data: String) void
    }

    class BaseEnergyMeterStream {
        -buffer: String
        +readStream() String
        +writeStream(data: String) void
    }

    class DataStreamDecorator {
        <<abstract>>
        #wrappedStream: DataStream
        +readStream() String
        +writeStream(data: String) void
        +getWrappedStream() DataStream
    }

    class AuthenticationDecorator {
        -expectedToken: String
        +writeStream(data: String) void
        +readStream() String
        +isValidToken(token: String) boolean
    }

    class CompressionDecorator {
        -compress(input: String) String
        -decompress(compressed: String) String
        +writeStream(data: String) void
        +readStream() String
    }

    class EncryptionDecorator {
        -keyBytes: byte[]
        -encrypt(plainText: String) String
        -decrypt(cipherText: String) String
        +writeStream(data: String) void
        +readStream() String
    }

    DataStream <|.. BaseEnergyMeterStream : implements
    DataStream <|.. DataStreamDecorator : implements
    DataStreamDecorator <|-- AuthenticationDecorator : extends
    DataStreamDecorator <|-- CompressionDecorator : extends
    DataStreamDecorator <|-- EncryptionDecorator : extends
    DataStreamDecorator o--> DataStream : wraps
```

---

### 3. Runtime Data Pipeline

The pipeline operates in two directions:
* **Ingestion (Outbound Write):** Plain text telemetry travels inward through the decorator layers (Authenticate $\to$ Compress $\to$ Encrypt $\to$ Store in Base).
* **Retrieval (Inbound Read):** Encoded telemetry travels outward through the decorator layers (Base $\to$ Decrypt $\to$ Decompress $\to$ Plain Text).

```mermaid
sequenceDiagram
    autonumber
    actor Client as Smart Meter Client / JSF UI
    participant Auth as AuthenticationDecorator
    participant Comp as CompressionDecorator
    participant Enc as EncryptionDecorator
    participant Base as BaseEnergyMeterStream
    participant DB as MySQL (energy_readings)

    Note over Client, DB: INGESTION PIPELINE (writeStream)
    Client->>Auth: writeStream("AUTH:token|rawPayload")
    Auth->>Auth: Validates token against expected token
    Auth->>Comp: writeStream("rawPayload")
    Comp->>Comp: GZIP deflates string & Base64 encodes ("CMP:...")
    Comp->>Enc: writeStream("CMP:...")
    Enc->>Enc: AES-128 encrypts string & Base64 encodes ("ENC:...")
    Enc->>Base: writeStream("ENC:...")
    Base->>Base: Stores processed string in internal buffer
    Base-->>DB: EnergyService persists reading to MySQL

    Note over Client, DB: RETRIEVAL PIPELINE (readStream)
    Client->>Enc: readStream()
    Enc->>Comp: readStream()
    Comp->>Base: readStream() -> returns "ENC:..."
    Base-->>Comp: "ENC:..."
    Comp-->>Enc: "ENC:..."
    Enc->>Enc: Decrypts AES-128 ciphertext -> yields "CMP:..."
    Enc-->>Comp: "CMP:..."
    Comp->>Comp: Decompresses GZIP payload -> yields "rawPayload"
    Comp-->>Client: Returns original raw telemetry string
```

---

### 4. File-by-File Implementation Walkthrough

All files for Feature A reside under package `com.smartcity360.energy` (Modular Monolith / Package-by-Feature):

| File | Role in Architecture | Key Responsibility |
| :--- | :--- | :--- |
| [`DataStream.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/DataStream.java) | **Component Interface** | Contract defining `readStream()` and `writeStream(String data)` |
| [`BaseEnergyMeterStream.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/BaseEnergyMeterStream.java) | **Concrete Component** | Leaf component storing/returning the raw telemetry string buffer |
| [`DataStreamDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/DataStreamDecorator.java) | **Abstract Decorator** | Base wrapper implementing `DataStream` and delegating to wrapped instance |
| [`AuthenticationDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/AuthenticationDecorator.java) | **Concrete Decorator** | Inspects and validates security tokens/headers |
| [`CompressionDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/CompressionDecorator.java) | **Concrete Decorator** | Compresses with GZIP on write; decompresses on read |
| [`EncryptionDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EncryptionDecorator.java) | **Concrete Decorator** | Encrypts with AES-128 on write; decrypts on read |
| [`EnergyReading.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyReading.java) | **JPA Entity** | Maps database table `energy_readings` |
| [`EnergyReadingRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyReadingRepository.java) | **Repository Layer** | Executes Jakarta Persistence (`EntityManager`) CRUD queries |
| [`EnergyService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyService.java) | **Service Layer** | CDI `@ApplicationScoped` bean orchestrating dynamic pipeline composition |
| [`EnergyController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyController.java) | **JSF Controller** | Jakarta Faces `@Named @RequestScoped` bean binding UI inputs |
| [`energy.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/energy.xhtml) | **Presentation View** | Web UI with form controls, pipeline status, and real-time database table |

---

#### 4.1. The Component Interface: [`DataStream.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/DataStream.java)

This is the common interface that guarantees both raw components and all decorators can be treated interchangeably.

```java
package com.smartcity360.energy;

public interface DataStream {
    String readStream();
    void writeStream(String data);
}
```

* **`readStream()`**: Reads and unwraps data from the stream.
* **`writeStream(String data)`**: Transforms (authenticates, compresses, encrypts) and writes data downstream.

---

#### 4.2. The Concrete Component: [`BaseEnergyMeterStream.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/BaseEnergyMeterStream.java)

The core object at the center of the decorator onion. It has no knowledge of encryption, compression, or tokens—it simply stores the payload in memory.

```java
package com.smartcity360.energy;

public class BaseEnergyMeterStream implements DataStream {

    private String buffer;

    public BaseEnergyMeterStream() {
        this.buffer = "";
    }

    public BaseEnergyMeterStream(String initialData) {
        this.buffer = initialData != null ? initialData : "";
    }

    @Override
    public String readStream() {
        return this.buffer;
    }

    @Override
    public void writeStream(String data) {
        this.buffer = data != null ? data : "";
    }
}
```

---

#### 4.3. The Abstract Decorator: [`DataStreamDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/DataStreamDecorator.java)

Implements `DataStream` and maintains a protected reference to the wrapped `DataStream`. By default, it delegates all calls directly to the wrapped stream.

```java
package com.smartcity360.energy;

public abstract class DataStreamDecorator implements DataStream {

    protected DataStream wrappedStream;

    public DataStreamDecorator(DataStream wrappedStream) {
        if (wrappedStream == null) {
            throw new IllegalArgumentException("Wrapped DataStream cannot be null");
        }
        this.wrappedStream = wrappedStream;
    }

    @Override
    public String readStream() {
        return wrappedStream.readStream();
    }

    @Override
    public void writeStream(String data) {
        wrappedStream.writeStream(data);
    }

    public DataStream getWrappedStream() {
        return wrappedStream;
    }
}
```

---

#### 4.4. Security Validation: [`AuthenticationDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/AuthenticationDecorator.java)

Intercepts `writeStream` to verify security tokens. If the token is invalid or missing, it rejects the transmission by throwing a `SecurityException`. Once verified, it strips the auth header and forwards the clean payload down the pipeline.

```java
package com.smartcity360.energy;

public class AuthenticationDecorator extends DataStreamDecorator {

    public static final String DEFAULT_AUTH_TOKEN = "CITY360_ENERGY_STREAM_TOKEN_2026";
    public static final String AUTH_PREFIX = "AUTH:";
    public static final String AUTH_DELIMITER = "|";

    private final String expectedToken;

    public AuthenticationDecorator(DataStream wrappedStream) {
        this(wrappedStream, DEFAULT_AUTH_TOKEN);
    }

    public AuthenticationDecorator(DataStream wrappedStream, String expectedToken) {
        super(wrappedStream);
        this.expectedToken = (expectedToken != null && !expectedToken.isBlank())
                ? expectedToken
                : DEFAULT_AUTH_TOKEN;
    }

    @Override
    public void writeStream(String data) {
        if (data == null || data.isBlank()) {
            throw new SecurityException("Authentication failed: Stream data cannot be empty");
        }

        String payload = data;

        // Check if data contains an explicit AUTH header (e.g. AUTH:token|payload)
        if (data.startsWith(AUTH_PREFIX)) {
            int delimiterIndex = data.indexOf(AUTH_DELIMITER);
            if (delimiterIndex == -1) {
                throw new SecurityException("Authentication failed: Malformed AUTH header in telemetry stream");
            }
            String token = data.substring(AUTH_PREFIX.length(), delimiterIndex).trim();
            if (!isValidToken(token)) {
                throw new SecurityException("Authentication failed: Invalid authentication token '" + token + "'");
            }
            payload = data.substring(delimiterIndex + 1);
        } else {
            if (!isValidToken(expectedToken)) {
                throw new SecurityException("Authentication failed: Telemetry security credentials not authorized");
            }
        }

        super.writeStream(payload);
    }

    public boolean isValidToken(String token) {
        return token != null && !token.isBlank() && token.equals(expectedToken);
    }
}
```

---

#### 4.5. Bandwidth Optimization: [`CompressionDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/CompressionDecorator.java)

Applies **GZIP compression** and **Base64 encoding** during writes, and reverses the process during reads:
* Prefix: `CMP:` marks compressed strings.
* Compression ratio typically achieves 40%–70% size reduction on telemetry strings.

```java
package com.smartcity360.energy;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class CompressionDecorator extends DataStreamDecorator {

    private static final String PREFIX = "CMP:";

    public CompressionDecorator(DataStream wrappedStream) {
        super(wrappedStream);
    }

    @Override
    public void writeStream(String data) {
        if (data == null || data.isEmpty()) {
            super.writeStream(data);
            return;
        }
        String compressed = compress(data);
        super.writeStream(compressed);
    }

    @Override
    public String readStream() {
        String data = super.readStream();
        if (data == null || !data.startsWith(PREFIX)) {
            return data;
        }
        return decompress(data);
    }

    private String compress(String input) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (GZIPOutputStream gzipOut = new GZIPOutputStream(baos)) {
                gzipOut.write(input.getBytes(StandardCharsets.UTF_8));
            }
            return PREFIX + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException("Compression failed in telemetry stream", e);
        }
    }

    private String decompress(String compressedWithPrefix) {
        try {
            String base64Content = compressedWithPrefix.substring(PREFIX.length());
            byte[] compressedBytes = Base64.getDecoder().decode(base64Content);
            ByteArrayInputStream bais = new ByteArrayInputStream(compressedBytes);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (GZIPInputStream gzipIn = new GZIPInputStream(bais)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = gzipIn.read(buffer)) > 0) {
                    baos.write(buffer, 0, len);
                }
            }
            return baos.toString(StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decompression failed in telemetry stream", e);
        }
    }
}
```

---

#### 4.6. Data Protection: [`EncryptionDecorator.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EncryptionDecorator.java)

Secures data using standard **AES-128 (Advanced Encryption Standard)** in ECB mode with PKCS5 padding, outputting Base64 text prefixed with `ENC:`.
* Reads automatically recognize the `ENC:` prefix, decrypt with the cipher key, and return the decrypted text.

```java
package com.smartcity360.energy;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class EncryptionDecorator extends DataStreamDecorator {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/ECB/PKCS5Padding";
    private static final String DEFAULT_KEY = "SmartCity360Key!"; // 16-byte key
    private static final String PREFIX = "ENC:";

    private final byte[] keyBytes;

    public EncryptionDecorator(DataStream wrappedStream) {
        this(wrappedStream, DEFAULT_KEY);
    }

    public EncryptionDecorator(DataStream wrappedStream, String key) {
        super(wrappedStream);
        this.keyBytes = (key == null || key.length() != 16)
                ? DEFAULT_KEY.getBytes(StandardCharsets.UTF_8)
                : key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public void writeStream(String data) {
        if (data == null || data.isEmpty()) {
            super.writeStream(data);
            return;
        }
        super.writeStream(encrypt(data));
    }

    @Override
    public String readStream() {
        String data = super.readStream();
        if (data == null || !data.startsWith(PREFIX)) {
            return data;
        }
        return decrypt(data);
    }

    private String encrypt(String plainText) {
        try {
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed in telemetry stream", e);
        }
    }

    private String decrypt(String cipherTextWithPrefix) {
        try {
            String base64Cipher = cipherTextWithPrefix.substring(PREFIX.length());
            byte[] cipherBytes = Base64.getDecoder().decode(base64Cipher);
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            return new String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed in telemetry stream", e);
        }
    }
}
```

---

#### 4.7. Persistence Layer: [`EnergyReading.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyReading.java) & [`EnergyReadingRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyReadingRepository.java)

* **[`EnergyReading.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyReading.java)** stores both the human-readable `rawPayload` and the secure `processedPayload` generated by the pipeline:
  ```sql
  CREATE TABLE energy_readings (
      id BIGINT AUTO_INCREMENT PRIMARY KEY,
      meter_id VARCHAR(50) NOT NULL,
      raw_payload TEXT NOT NULL,
      processed_payload TEXT NOT NULL,
      timestamp DATETIME NOT NULL,
      created_at DATETIME NOT NULL
  );
  ```
* **[`EnergyReadingRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyReadingRepository.java)** injects the Jakarta Persistence `EntityManager` connected to MySQL via Payara's JNDI datasource `jdbc/SmartCity360DS`.

```java
@ApplicationScoped
public class EnergyReadingRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    @Transactional
    public EnergyReading save(EnergyReading reading) {
        if (reading.getId() == null) {
            em.persist(reading);
            return reading;
        } else {
            return em.merge(reading);
        }
    }

    public List<EnergyReading> findAll() {
        return em.createQuery("SELECT e FROM EnergyReading e ORDER BY e.timestamp DESC", EnergyReading.class)
                .getResultList();
    }
}
```

---

#### 4.8. Pipeline Assembler: [`EnergyService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyService.java)

This is where the Decorator Pattern comes to life. Based on boolean flags passed at runtime (`authenticate`, `compress`, `encrypt`), `EnergyService` dynamically wraps the base stream:

```java
@ApplicationScoped
public class EnergyService {

    @Inject
    private EnergyReadingRepository repository;

    @Transactional
    public EnergyReading ingestTelemetry(String meterId,
                                         String rawPayload,
                                         boolean authenticate,
                                         String clientAuthToken,
                                         boolean compress,
                                         boolean encrypt) {

        // 1. Core Component
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();
        DataStream pipeline = baseStream;

        // 2. Attach Decorators in Pipeline Order
        if (encrypt) {
            pipeline = new EncryptionDecorator(pipeline);
        }
        if (compress) {
            pipeline = new CompressionDecorator(pipeline);
        }
        if (authenticate) {
            pipeline = new AuthenticationDecorator(pipeline, SERVER_AUTH_TOKEN);
        }

        // 3. Format input stream with client AUTH token if enabled
        String dataToWrite = rawPayload;
        if (authenticate && !rawPayload.startsWith(AuthenticationDecorator.AUTH_PREFIX)) {
            String token = (clientAuthToken != null) ? clientAuthToken : "";
            dataToWrite = AuthenticationDecorator.AUTH_PREFIX + token + AuthenticationDecorator.AUTH_DELIMITER + rawPayload;
        }

        // 4. Execute stream write through the decorator chain
        pipeline.writeStream(dataToWrite);

        // 5. The base stream holds the final processed payload
        String processedPayload = baseStream.readStream();

        // 6. Build and persist entity
        EnergyReading reading = new EnergyReading(meterId, rawPayload, processedPayload, LocalDateTime.now());
        return repository.save(reading);
    }
}
```

#### Why Wrap in that Order?
When assembling:
```java
pipeline = baseStream;
pipeline = new EncryptionDecorator(pipeline);
pipeline = new CompressionDecorator(pipeline);
pipeline = new AuthenticationDecorator(pipeline);
```
The call to `pipeline.writeStream(data)` executes from outermost to innermost:
1. `AuthenticationDecorator` validates token and strips `AUTH:...|`.
2. `CompressionDecorator` compresses data $\to$ `CMP:...`.
3. `EncryptionDecorator` encrypts compressed data $\to$ `ENC:...`.
4. `BaseEnergyMeterStream` writes the final `ENC:...` into its buffer.

This guarantees maximum efficiency: **compressing before encrypting** reduces ciphertext size and removes entropy patterns.

---

#### 4.9. User Interface & Controller: [`EnergyController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyController.java) & [`energy.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/energy.xhtml)

* **[`EnergyController`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/energy/EnergyController.java):** A CDI `@Named @RequestScoped` bean that captures form fields (`meterId`, `rawPayload`, `enableAuthentication`, `enableCompression`, `enableEncryption`, `authToken`), invokes `energyService.ingestTelemetry()`, handles security exceptions with user-friendly alerts, and refreshes the data table.
* **[`energy.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/energy.xhtml):** Jakarta Faces 4.0 view styled with modern CSS cards, status indicators, and an interactive data table displaying IDs, timestamps, meter IDs, raw telemetry, and the processed ciphertext payload.

---

### 5. Key Software Engineering Principles Demonstrated

1. **Open / Closed Principle (OCP):**
   New decorators (such as `ChecksumDecorator`, `IpFilterDecorator`, or `RateLimitingDecorator`) can be added without modifying `DataStream`, `BaseEnergyMeterStream`, or existing decorators.
2. **Single Responsibility Principle (SRP):**
   * `BaseEnergyMeterStream` only stores data.
   * `AuthenticationDecorator` only checks security credentials.
   * `CompressionDecorator` only handles GZIP compression.
   * `EncryptionDecorator` only manages AES cryptography.
3. **Composition over Inheritance:**
   Decorators wrap instances at runtime rather than locking features into static compile-time inheritance hierarchies.
4. **Liskov Substitution Principle (LSP):**
   Any decorator can substitute for a `DataStream` without altering client behavior.

---


## Part B: Hierarchical Structure of Smart Zones (Composite Pattern)

### 1. Overview & Problem Context

Municipal infrastructure is inherently hierarchical. A smart city is organized into nested administrative and spatial tiers:
$$\text{City} \longrightarrow \text{Districts} \longrightarrow \text{Streets} \longrightarrow \text{Buildings / Facilities}$$

In a smart grid management platform, municipal operators must perform operations at any tier of this hierarchy without worrying about whether they are targeting a single structure or an entire geographical area:
1. **Aggregate Energy Reporting:** Calculating total energy consumption for the entire city, a single commercial district, a specific street, or an individual building.
2. **Emergency Power Management:** During grid instability or emergency repairs, operators must be able to shut down power or isolate any node in the tree. Shutting down a district should automatically cut power to all streets and buildings inside that district, while shutting down a single building should affect only that building.

#### Why the Composite Pattern?
Without the **Composite Pattern**, client code would be littered with cumbersome type checks and nested loops:
```java
// Anti-pattern without Composite Pattern:
if (node instanceof City) {
    for (District d : node.getDistricts()) {
        for (Street s : d.getStreets()) {
            for (Building b : s.getBuildings()) {
                total += b.getUsage();
            }
        }
    }
} else if (node instanceof District) { ... }
```
This rigid design violates the Open/Closed Principle; adding a new zone tier (e.g., `Ward` or `Substation`) would break code across the entire system.

The **Composite Pattern** (Gang of Four Structural Pattern) solves this by:
* Defining a uniform component interface ([`CityComponent`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CityComponent.java)) implemented by both terminal leaf nodes ([`Building`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/Building.java)) and structural containers ([`CompositeZone`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CompositeZone.java)).
* Enabling clients to invoke operations like `reportUsage()` or `shutdownPower()` uniformly on any node in the tree. Containers recursively delegate the call down to their children, producing natural aggregation and cascading actions.

---

### 2. Architecture & Class Diagram

```mermaid
classDiagram
    direction TB
    class CityComponent {
        <<interface>>
        +getId() Long
        +getName() String
        +getZoneType() ZoneType
        +isPowerActive() boolean
        +displayDetails() void
        +shutdownPower() void
        +reportUsage() double
    }

    class ZoneType {
        <<enumeration>>
        CITY
        DISTRICT
        STREET
        BUILDING
    }

    class Building {
        -id: Long
        -name: String
        -energyUsage: double
        -powerActive: boolean
        +displayDetails() void
        +shutdownPower() void
        +reportUsage() double
    }

    class CompositeZone {
        -id: Long
        -name: String
        -zoneType: ZoneType
        -powerActive: boolean
        -children: List~CityComponent~
        +add(component: CityComponent) void
        +remove(component: CityComponent) void
        +getChildren() List~CityComponent~
        +displayDetails() void
        +shutdownPower() void
        +reportUsage() double
    }

    CityComponent <|.. Building : implements (Leaf)
    CityComponent <|.. CompositeZone : implements (Composite)
    CompositeZone o--> CityComponent : contains children
    CityComponent ..> ZoneType : uses
```

---

### 3. Hierarchical Zone Graph & Recursive Execution Flow

#### Seed Sample Hierarchy
The database migration ([`V2__init_zones.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V2__init_zones.sql)) establishes the following default tree:

```
Metropolis City (Root: City, ID: 1)
 ├── Downtown Commercial District (District, ID: 2)
 │    ├── 5th Avenue Commercial (Street, ID: 4)
 │    │    ├── Metropolis Tech Tower (Building, ID: 7, 450.5 kWh)
 │    │    └── City Financial Center (Building, ID: 8, 620.0 kWh)
 │    └── Broadway Boulevard (Street, ID: 5)
 │         └── Grand Plaza Hotel (Building, ID: 9, 310.8 kWh)
 └── North Industrial Park (District, ID: 3)
      └── Foundry Road (Street, ID: 6)
           ├── Solar Power Substation A (Building, ID: 10, 1250.0 kWh)
           └── Smart Logistics Hub (Building, ID: 11, 780.2 kWh)
```

#### Recursive Usage Aggregation (`reportUsage()`)
When `reportUsage()` is called on the root `Metropolis City`:
```mermaid
sequenceDiagram
    autonumber
    actor Client as Operator / JSF View
    participant City as Metropolis City (CITY)
    participant Dist1 as Downtown District (DISTRICT)
    participant Dist2 as North Industrial Park (DISTRICT)
    participant St1 as 5th Avenue (STREET)
    participant B1 as Tech Tower (BUILDING)
    participant B2 as Financial Center (BUILDING)

    Client->>City: reportUsage()
    City->>Dist1: reportUsage()
    Dist1->>St1: reportUsage()
    St1->>B1: reportUsage() -> 450.5 kWh
    St1->>B2: reportUsage() -> 620.0 kWh
    St1-->>Dist1: 1070.5 kWh (+ Broadway: 310.8 = 1381.3 kWh)
    Dist1-->>City: returns 1381.3 kWh
    City->>Dist2: reportUsage()
    Dist2-->>City: returns 2030.2 kWh
    City-->>Client: Total City Usage = 3411.5 kWh
```

#### Recursive Cascading Shutdown (`shutdownPower()`)
If an operator cuts power to `Downtown Commercial District` (ID: 2):
```
shutdownPower() on ID: 2 (Downtown Commercial District)
 │
 ├── Disables District Power (powerActive = false)
 ├── Cascades to 5th Avenue Commercial (Street, ID: 4)
 │    ├── Cascades to Metropolis Tech Tower (Building, ID: 7) -> powerActive = false
 │    └── Cascades to City Financial Center (Building, ID: 8) -> powerActive = false
 └── Cascades to Broadway Boulevard (Street, ID: 5)
      └── Cascades to Grand Plaza Hotel (Building, ID: 9) -> powerActive = false
```
Subsequent calls to `reportUsage()` on `Downtown Commercial District` immediately return `0.0 kWh`, reflecting the power cutoff across all sub-components.

---

### 4. File-by-File Implementation Walkthrough

All files for Feature B reside under package `com.smartcity360.zones`:

| File | Role in Architecture | Key Responsibility |
| :--- | :--- | :--- |
| [`CityComponent.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CityComponent.java) | **Component Interface** | Unified contract for both composite containers and leaf buildings |
| [`ZoneType.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneType.java) | **Enumeration** | Defines hierarchical tiers: `CITY`, `DISTRICT`, `STREET`, `BUILDING` |
| [`Building.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/Building.java) | **Leaf Node** | Represents terminal energy consumer with base usage and power state |
| [`CompositeZone.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CompositeZone.java) | **Composite (Container)** | Holds child `CityComponent` elements; delegates operations recursively |
| [`ZoneEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneEntity.java) | **JPA Entity** | Self-referencing table `hierarchical_zones` in MySQL (`parent_id`) |
| [`V2__init_zones.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V2__init_zones.sql) | **Flyway Migration** | Creates schema with self-referencing foreign key and seeds sample tree |
| [`ZoneRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneRepository.java) | **Repository Layer** | Executes Jakarta Persistence queries for root zones and parent-child lookups |
| [`ZoneService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneService.java) | **Service Layer** | Reconstructs in-memory composite tree from DB and executes recursive actions |
| [`ZoneController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneController.java) | **JSF Controller** | Jakarta Faces `@Named @RequestScoped` bean binding UI controls |
| [`zones.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/zones.xhtml) | **Presentation View** | Administrative web UI displaying the zone graph and shutdown controls |

---

#### 4.1. The Component Interface: [`CityComponent.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CityComponent.java) & [`ZoneType.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneType.java)

This interface defines the common contract that allows client code to treat leaf structures and composite containers identically.

```java
package com.smartcity360.zones;

public interface CityComponent {
    Long getId();
    String getName();
    ZoneType getZoneType();
    boolean isPowerActive();
    void displayDetails();
    void shutdownPower();
    double reportUsage();
}
```

The `ZoneType` enum defines the municipal tiers:
```java
package com.smartcity360.zones;

public enum ZoneType {
    CITY,
    DISTRICT,
    STREET,
    BUILDING
}
```

---

#### 4.2. The Leaf Node: [`Building.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/Building.java)

The leaf node has no children. It represents actual physical structures consuming electrical power (e.g., data centers, substations, residential towers).
* If `powerActive` is true, it reports its measured `energyUsage`.
* If power is shut down (`powerActive == false`), its consumption immediately drops to `0.0 kWh`.

```java
package com.smartcity360.zones;

import java.util.logging.Level;
import java.util.logging.Logger;

public class Building implements CityComponent {

    private static final Logger LOGGER = Logger.getLogger(Building.class.getName());

    private Long id;
    private String name;
    private double energyUsage;
    private boolean powerActive;

    public Building(Long id, String name, double energyUsage, boolean powerActive) {
        this.id = id;
        this.name = name;
        this.energyUsage = energyUsage;
        this.powerActive = powerActive;
    }

    @Override
    public ZoneType getZoneType() {
        return ZoneType.BUILDING;
    }

    @Override
    public void shutdownPower() {
        this.powerActive = false;
        LOGGER.log(Level.INFO, "-> Power SHUT DOWN for Building [{0}] (ID: {1})", new Object[]{name, id});
    }

    @Override
    public double reportUsage() {
        return powerActive ? energyUsage : 0.0;
    }

    @Override
    public void displayDetails() {
        LOGGER.log(Level.INFO, "  [LEAF: Building] ID={0}, Name=''{1}'', Power={2}, BaseUsage={3} kWh",
                new Object[]{id, name, powerActive ? "ON" : "OFF", energyUsage});
    }

    // Getters and setters omitted for brevity...
}
```

---

#### 4.3. The Composite Container: [`CompositeZone.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CompositeZone.java)

Represents higher-level administrative zones (`CITY`, `DISTRICT`, or `STREET`). It holds an internal collection of `CityComponent` children (`List<CityComponent>`) and implements the exact same interface:
* **`add(CityComponent component)`** / **`remove(CityComponent component)`**: Manages children dynamically.
* **`reportUsage()`**: Recursively iterates through all children and sums their reported consumption using Java streams.
* **`shutdownPower()`**: Sets its own status to `false` and recursively calls `shutdownPower()` on each child component.

```java
package com.smartcity360.zones;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CompositeZone implements CityComponent {

    private static final Logger LOGGER = Logger.getLogger(CompositeZone.class.getName());

    private Long id;
    private String name;
    private ZoneType zoneType;
    private boolean powerActive;
    private final List<CityComponent> children = new ArrayList<>();

    public CompositeZone(Long id, String name, ZoneType zoneType, boolean powerActive) {
        if (zoneType == ZoneType.BUILDING) {
            throw new IllegalArgumentException("CompositeZone cannot be of leaf type BUILDING.");
        }
        this.id = id;
        this.name = name;
        this.zoneType = zoneType;
        this.powerActive = powerActive;
    }

    public void add(CityComponent component) {
        if (component != null && !children.contains(component)) {
            children.add(component);
        }
    }

    public void remove(CityComponent component) {
        if (component != null) {
            children.remove(component);
        }
    }

    public List<CityComponent> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public double reportUsage() {
        if (!powerActive) {
            return 0.0;
        }
        // Recursively sum energy usage of all children
        return children.stream()
                .mapToDouble(CityComponent::reportUsage)
                .sum();
    }

    @Override
    public void shutdownPower() {
        this.powerActive = false;
        LOGGER.log(Level.INFO, "==> Triggering recursive POWER SHUTDOWN for {0} [{1}]", new Object[]{zoneType, name});

        // Recursively shut down power across all child components
        for (CityComponent child : children) {
            child.shutdownPower();
        }
    }

    @Override
    public void displayDetails() {
        LOGGER.log(Level.INFO, "[CONTAINER: {0}] ID={1}, Name=''{2}'', Power={3}, Children={4}",
                new Object[]{zoneType, id, name, powerActive ? "ON" : "OFF", children.size()});
        for (CityComponent child : children) {
            child.displayDetails();
        }
    }
}
```

---

#### 4.4. Database Persistence: [`ZoneEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneEntity.java) & [`V2__init_zones.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V2__init_zones.sql)

To store arbitrary tree hierarchies in relational MySQL, an **Adjacency List** pattern is used where each row holds a self-referencing foreign key (`parent_id`) pointing to another row in the same table.

```sql
CREATE TABLE IF NOT EXISTS hierarchical_zones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    zone_type VARCHAR(20) NOT NULL,
    parent_id BIGINT NULL,
    energy_usage DOUBLE NOT NULL DEFAULT 0.0,
    power_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_hierarchical_zones_parent FOREIGN KEY (parent_id) 
        REFERENCES hierarchical_zones(id) ON DELETE CASCADE ON UPDATE CASCADE
);
```

In [`ZoneEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneEntity.java), JPA maps this self-referencing relationship:
```java
@Entity
@Table(name = "hierarchical_zones")
public class ZoneEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "zone_type", nullable = false, length = 20)
    private ZoneType zoneType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private ZoneEntity parent;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<ZoneEntity> subZones = new ArrayList<>();

    @Column(name = "energy_usage", nullable = false)
    private double energyUsage = 0.0;

    @Column(name = "power_active", nullable = false)
    private boolean powerActive = true;
    
    // Constructors, lifecycle hooks, and accessors...
}
```

---

#### 4.5. Repository Layer: [`ZoneRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneRepository.java)

Provides `EntityManager` operations for querying root nodes, child branches, and updating live power status:
```java
@ApplicationScoped
public class ZoneRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public List<ZoneEntity> findRootZones() {
        return em.createQuery("SELECT z FROM ZoneEntity z WHERE z.parent IS NULL ORDER BY z.name ASC", ZoneEntity.class)
                .getResultList();
    }

    public List<ZoneEntity> findByParentId(Long parentId) {
        if (parentId == null) {
            return findRootZones();
        }
        return em.createQuery("SELECT z FROM ZoneEntity z WHERE z.parent.id = :parentId ORDER BY z.name ASC", ZoneEntity.class)
                .setParameter("parentId", parentId)
                .getResultList();
    }

    @Transactional
    public void updatePowerStatus(Long zoneId, boolean powerActive) {
        ZoneEntity entity = em.find(ZoneEntity.class, zoneId);
        if (entity != null) {
            entity.setPowerActive(powerActive);
            em.merge(entity);
        }
    }
}
```

---

#### 4.6. Service Layer & Tree Builder: [`ZoneService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneService.java)

Acts as the bridge between flat relational database records and the in-memory Composite object graph:
1. **`buildFullCompositeTree()`**: Fetches all zone records from MySQL in a single query, groups children by `parent_id` in a `Map<Long, List<ZoneEntity>>`, and recursively builds the `CityComponent` composite tree.
2. **`shutdownZonePower(Long zoneId)`**: Executes in-memory composite shutdown and recursively persists `powerActive = false` down the MySQL database branch.
3. **`reportTotalUsage(Long zoneId)`**: Builds the composite tree and delegates to `tree.reportUsage()`.

```java
@ApplicationScoped
public class ZoneService {

    @Inject
    private ZoneRepository repository;

    public CityComponent buildFullCompositeTree() {
        List<ZoneEntity> allEntities = repository.findAll();
        Map<Long, List<ZoneEntity>> childrenMap = allEntities.stream()
                .filter(e -> e.getParent() != null && e.getParent().getId() != null)
                .collect(Collectors.groupingBy(e -> e.getParent().getId()));

        List<ZoneEntity> rootEntities = allEntities.stream()
                .filter(e -> e.getParent() == null)
                .toList();

        if (rootEntities.size() == 1) {
            return assembleCompositeNode(rootEntities.get(0), childrenMap);
        }

        CompositeZone superRoot = new CompositeZone(0L, "Municipal Urban Center", ZoneType.CITY, true);
        for (ZoneEntity root : rootEntities) {
            superRoot.add(assembleCompositeNode(root, childrenMap));
        }
        return superRoot;
    }

    private CityComponent assembleCompositeNode(ZoneEntity entity, Map<Long, List<ZoneEntity>> childrenMap) {
        if (entity.getZoneType() == ZoneType.BUILDING) {
            return new Building(entity.getId(), entity.getName(), entity.getEnergyUsage(), entity.isPowerActive());
        }

        CompositeZone container = new CompositeZone(entity.getId(), entity.getName(), entity.getZoneType(), entity.isPowerActive());
        List<ZoneEntity> children = childrenMap.getOrDefault(entity.getId(), Collections.emptyList());
        for (ZoneEntity childEntity : children) {
            container.add(assembleCompositeNode(childEntity, childrenMap));
        }
        return container;
    }

    @Transactional
    public void shutdownZonePower(Long zoneId) {
        CityComponent tree = buildCompositeTreeById(zoneId);
        tree.shutdownPower();
        shutdownDatabaseBranch(zoneId);
    }

    private void shutdownDatabaseBranch(Long zoneId) {
        repository.updatePowerStatus(zoneId, false);
        for (ZoneEntity child : repository.findByParentId(zoneId)) {
            shutdownDatabaseBranch(child.getId());
        }
    }
}
```

---

#### 4.7. Web Presentation & Administration: [`ZoneController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneController.java) & [`zones.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/zones.xhtml)

* **[`ZoneController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/ZoneController.java):** Exposes `shutdownSelectedZone()` and `restoreSelectedZone()` action methods to the JSF view, computes aggregate city consumption via `rootComponent.reportUsage()`, and refreshes the tree state after mutations.
* **[`zones.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/zones.xhtml):** Presents an interactive management dashboard featuring:
  - **KPI Metrics:** Total municipal consumption (kWh) calculated in real time.
  - **Emergency Shutdown Controls:** Dropdown selector to trigger cascading power shutoffs at City, District, Street, or Building levels.
  - **Zone Hierarchy Data Table:** Clean tabular view showing Zone ID, Name, Tier Badge, Parent Zone, Power Status, and Energy Usage formatted with `<f:convertNumber>`.

---

### 5. Key Software Engineering Principles Demonstrated

1. **Uniformity / Polymorphic Substitution (Liskov Substitution Principle):**
   Client code (such as `ZoneService` and `ZoneController`) interacts strictly through the [`CityComponent`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/zones/CityComponent.java) interface without needing to check `instanceof Building` or `instanceof CompositeZone`.
2. **Recursive Composition (Part-Whole Hierarchy):**
   Containers can contain other containers or leaves, allowing arbitrarily deep nested hierarchies (e.g., adding `Substation`, `Floor`, or `Apartment` nodes in the future requires zero changes to the recursion mechanism).
3. **Open / Closed Principle (OCP):**
   New component types (e.g., `SolarFarm`, `EVChargingStationCluster`) can be added by implementing `CityComponent` without touching existing composite code.
4. **Single Responsibility Principle (SRP):**
   - `Building` handles only leaf-level consumption and local state.
   - `CompositeZone` handles only child containment and recursive delegation.
   - `ZoneService` handles database graph traversal and entity conversion.

---


## Part C: Escalation of Citizen Complaints (Chain of Responsibility Pattern)

### 1. Overview & Problem Context

In a municipal smart city administration, citizens constantly report issues, grievances, and emergency situations across various sectors:
* A repainting request for a park bench or general inquiries.
* A flickering streetlight or localized sidewalk pothole.
* A main water pipe rupture causing flooding on a major avenue.
* A district electrical substation explosion causing citywide blackouts and safety hazards.

These complaints differ dramatically in urgency, required expertise, and administrative authority:
1. **Low Severity (Routine):** Minor maintenance or standard public queries that can be resolved directly by frontline municipal clerks (**Local Staff**).
2. **Medium Severity (Technical / Departmental):** Localized infrastructure issues requiring field crew dispatch, work orders, and departmental oversight (**Supervisor**).
3. **High Severity (Executive):** Widespread disruptions or safety risks requiring municipal leadership, budget reallocation, and priority urban intervention (**City Manager**).
4. **Critical Severity (Emergency / Disaster):** Immediate civic emergencies requiring executive intervention, the Mayor's office, and disaster response teams (**City Manager Emergency Protocol**).

#### Why the Chain of Responsibility Pattern?
In traditional architectures, developers often write monolithic, hardcoded dispatch logic:
```java
// Anti-pattern without Chain of Responsibility:
if (complaint.getSeverity().equals("Low")) {
    localStaff.handle(complaint);
} else if (complaint.getSeverity().equals("Medium")) {
    supervisor.handle(complaint);
} else if (complaint.getSeverity().equals("High")) {
    cityManager.handle(complaint);
} else if (complaint.getSeverity().equals("Critical")) {
    mayorOffice.handle(complaint);
}
```
This rigid design tightly couples the submission system to every specific handler. If the city introduces an intermediary tier (such as an automated AI triage system or an Emergency Services Dispatcher), the central controller must be modified and retested, directly violating the **Open/Closed Principle**.

The **Chain of Responsibility Pattern** (Gang of Four Behavioral Pattern) decouples the sender of a request from its receivers:
* Handlers are structured as a linear sequence of autonomous nodes ([`ComplaintHandler`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintHandler.java)).
* The client passes the complaint ([`Complaint`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/Complaint.java)) to the first handler in the chain.
* Each handler examines the request: if it falls within its capability and authority tier, it resolves the issue; otherwise, it seamlessly forwards the request to the `nextHandler`.

---

### 2. Architecture & Class Diagram

```mermaid
classDiagram
    direction TB
    class Complaint {
        -id: Long
        -citizenName: String
        -description: String
        -severityLevel: String
        -status: String
        -currentHandler: String
        -resolutionNotes: String
        +markResolved(handlerName: String, notes: String) void
        +markInProgress(handlerName: String, notes: String) void
        +markEscalated(handlerName: String, notes: String) void
    }

    class ComplaintHandler {
        <<abstract>>
        #nextHandler: ComplaintHandler
        +setNextHandler(handler: ComplaintHandler) void
        +getNextHandler() ComplaintHandler
        +handleComplaint(complaint: Complaint)* void
    }

    class LocalStaffHandler {
        +handleComplaint(complaint: Complaint) void
    }

    class SupervisorHandler {
        +handleComplaint(complaint: Complaint) void
    }

    class CityManagerHandler {
        +handleComplaint(complaint: Complaint) void
    }

    ComplaintHandler <|-- LocalStaffHandler : extends (Tier 1: Low)
    ComplaintHandler <|-- SupervisorHandler : extends (Tier 2: Medium)
    ComplaintHandler <|-- CityManagerHandler : extends (Tier 3: High/Critical)
    ComplaintHandler o--> ComplaintHandler : nextHandler
    ComplaintHandler ..> Complaint : processes
```

---

### 3. Escalation Pipeline & Execution Flow

The chain is assembled in order of increasing authority:
$$\text{LocalStaffHandler (Tier 1)} \longrightarrow \text{SupervisorHandler (Tier 2)} \longrightarrow \text{CityManagerHandler (Tier 3)}$$

```mermaid
sequenceDiagram
    autonumber
    actor Citizen as Citizen / Web UI
    participant Service as ComplaintService
    participant Tier1 as LocalStaffHandler (Tier 1)
    participant Tier2 as SupervisorHandler (Tier 2)
    participant Tier3 as CityManagerHandler (Tier 3)
    participant DB as MySQL (citizen_complaint_escalations)

    Note over Citizen, DB: SCENARIO 1: LOW SEVERITY (Park bench repainting)
    Citizen->>Service: processComplaint("John Doe", "Park bench needs paint", "Low")
    Service->>Tier1: handleComplaint(complaint)
    Tier1->>Tier1: Severity is 'Low' -> Resolve locally
    Tier1-->>Service: status = "RESOLVED", handler = "Local Staff"
    Service->>DB: Persist resolved complaint

    Note over Citizen, DB: SCENARIO 2: MEDIUM SEVERITY (Flickering streetlight)
    Citizen->>Service: processComplaint("Alice Smith", "Flickering streetlight", "Medium")
    Service->>Tier1: handleComplaint(complaint)
    Tier1->>Tier2: Severity is 'Medium' -> Forward to nextHandler
    Tier2->>Tier2: Severity is 'Medium' -> Resolve with work order
    Tier2-->>Service: status = "RESOLVED", handler = "Supervisor"
    Service->>DB: Persist resolved complaint

    Note over Citizen, DB: SCENARIO 3: HIGH SEVERITY (Water pipe burst)
    Citizen->>Service: processComplaint("Robert Johnson", "Water main ruptured", "High")
    Service->>Tier1: handleComplaint(complaint)
    Tier1->>Tier2: Forward to nextHandler
    Tier2->>Tier3: Forward to nextHandler
    Tier3->>Tier3: Severity is 'High' -> Deploy urban action team
    Tier3-->>Service: status = "IN_PROGRESS", handler = "City Manager"
    Service->>DB: Persist high-priority complaint

    Note over Citizen, DB: SCENARIO 4: CRITICAL SEVERITY (Substation explosion)
    Citizen->>Service: processComplaint("Elena Rostova", "Substation on fire", "Critical")
    Service->>Tier1: handleComplaint(complaint)
    Tier1->>Tier2: Forward to nextHandler
    Tier2->>Tier3: Forward to nextHandler
    Tier3->>Tier3: Severity is 'Critical' -> Emergency protocol activated
    Tier3-->>Service: status = "ESCALATED", handler = "City Manager"
    Service->>DB: Persist emergency escalated complaint
```

---

### 4. File-by-File Implementation Walkthrough

All files for Feature C reside under package `com.smartcity360.complaints`:

| File | Role in Architecture | Key Responsibility |
| :--- | :--- | :--- |
| [`Complaint.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/Complaint.java) | **Request Model** | Domain request holding citizen name, description, severity, status, and notes |
| [`ComplaintHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintHandler.java) | **Abstract Handler** | Defines `handleComplaint` contract and maintains link to `nextHandler` |
| [`LocalStaffHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/LocalStaffHandler.java) | **Concrete Handler (Tier 1)** | Resolves `Low` severity complaints or forwards upward |
| [`SupervisorHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/SupervisorHandler.java) | **Concrete Handler (Tier 2)** | Resolves `Medium` severity complaints or forwards upward |
| [`CityManagerHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/CityManagerHandler.java) | **Concrete Handler (Tier 3)** | Manages `High` severity (`IN_PROGRESS`) and `Critical` emergencies (`ESCALATED`) |
| [`ComplaintEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintEntity.java) | **JPA Entity** | Maps table `citizen_complaint_escalations` in MySQL |
| [`V3__init_complaints.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V3__init_complaints.sql) | **Flyway Migration** | Creates schema and seeds sample complaints across all 4 severity levels |
| [`ComplaintRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintRepository.java) | **Repository Layer** | Provides JPA `EntityManager` queries by severity, handler, and status |
| [`ComplaintService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintService.java) | **Service Layer** | Initializes the handler chain, routes domain requests, and saves to database |
| [`ComplaintController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintController.java) | **JSF Controller** | Jakarta Faces `@Named @RequestScoped` bean binding UI inputs |
| [`complaints.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/complaints.xhtml) | **Presentation View** | Web UI with submission form, escalation pipeline badges, and real-time log table |

---

#### 4.1. The Domain Request Model: [`Complaint.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/Complaint.java)

This is the object that travels down the chain. Handlers inspect its attributes and mutate its status, current handler, and resolution notes as it is processed.

```java
package com.smartcity360.complaints;

import java.io.Serializable;

public class Complaint implements Serializable {

    private Long id;
    private String citizenName;
    private String description;
    private String severityLevel; // Low, Medium, High, Critical
    private String status = "SUBMITTED";
    private String currentHandler = "Pending";
    private String resolutionNotes;

    public Complaint(String citizenName, String description, String severityLevel) {
        this.citizenName = citizenName;
        this.description = description;
        this.severityLevel = severityLevel;
        this.status = "SUBMITTED";
        this.currentHandler = "Pending";
    }

    public void markResolved(String handlerName, String notes) {
        this.status = "RESOLVED";
        this.currentHandler = handlerName;
        this.resolutionNotes = notes;
    }

    public void markInProgress(String handlerName, String notes) {
        this.status = "IN_PROGRESS";
        this.currentHandler = handlerName;
        this.resolutionNotes = notes;
    }

    public void markEscalated(String handlerName, String notes) {
        this.status = "ESCALATED";
        this.currentHandler = handlerName;
        this.resolutionNotes = notes;
    }

    // Getters and Setters omitted for brevity...
}
```

---

#### 4.2. The Abstract Handler: [`ComplaintHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintHandler.java)

Defines the template for all handlers in the hierarchy. It encapsulates a reference to the next successor (`nextHandler`) and declares the abstract method `handleComplaint(Complaint complaint)`.

```java
package com.smartcity360.complaints;

public abstract class ComplaintHandler {

    protected ComplaintHandler nextHandler;

    public void setNextHandler(ComplaintHandler handler) {
        this.nextHandler = handler;
    }

    public ComplaintHandler getNextHandler() {
        return nextHandler;
    }

    /**
     * Processes the incoming complaint or delegates it to nextHandler.
     */
    public abstract void handleComplaint(Complaint complaint);
}
```

---

#### 4.3. Concrete Handlers

##### Tier 1: [`LocalStaffHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/LocalStaffHandler.java)
Frontline handler. Handles `Low` severity complaints immediately. If the severity is higher, it delegates to `nextHandler` (`SupervisorHandler`).

```java
package com.smartcity360.complaints;

public class LocalStaffHandler extends ComplaintHandler {

    @Override
    public void handleComplaint(Complaint complaint) {
        if (complaint == null) return;

        String severity = complaint.getSeverityLevel();
        if ("Low".equalsIgnoreCase(severity)) {
            complaint.markResolved(
                    "Local Staff",
                    "Resolved directly by Local Staff: standard municipal guidance and service schedule provided."
            );
        } else if (nextHandler != null) {
            nextHandler.handleComplaint(complaint);
        } else {
            complaint.setStatus("UNHANDLED");
        }
    }
}
```

##### Tier 2: [`SupervisorHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/SupervisorHandler.java)
Departmental tier. Handles `Medium` severity complaints by dispatching field maintenance crews. If the severity exceeds medium, it delegates to `nextHandler` (`CityManagerHandler`).

```java
package com.smartcity360.complaints;

public class SupervisorHandler extends ComplaintHandler {

    @Override
    public void handleComplaint(Complaint complaint) {
        if (complaint == null) return;

        String severity = complaint.getSeverityLevel();
        if ("Medium".equalsIgnoreCase(severity)) {
            complaint.markResolved(
                    "Supervisor",
                    "Resolved by Department Supervisor: field technical crew dispatched and repairs scheduled."
            );
        } else if (nextHandler != null) {
            nextHandler.handleComplaint(complaint);
        } else {
            complaint.setStatus("UNHANDLED");
        }
    }
}
```

##### Tier 3: [`CityManagerHandler.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/CityManagerHandler.java)
Executive tier. Handles both `High` severity complaints (setting status to `IN_PROGRESS` with urban task teams) and `Critical` emergencies (marking status as `ESCALATED` to initiate citywide disaster protocol).

```java
package com.smartcity360.complaints;

public class CityManagerHandler extends ComplaintHandler {

    @Override
    public void handleComplaint(Complaint complaint) {
        if (complaint == null) return;

        String severity = complaint.getSeverityLevel();
        if ("High".equalsIgnoreCase(severity)) {
            complaint.markInProgress(
                    "City Manager",
                    "Under review by City Manager: high-priority municipal action team deployed."
            );
        } else if ("Critical".equalsIgnoreCase(severity)) {
            complaint.markEscalated(
                    "City Manager",
                    "CRITICAL ESCALATION: Emergency municipal protocol activated by City Manager & Mayor's office."
            );
        } else if (nextHandler != null) {
            nextHandler.handleComplaint(complaint);
        } else {
            complaint.setStatus("UNHANDLED");
            complaint.setCurrentHandler("City Manager");
            complaint.setResolutionNotes("Uncategorized severity level. Under generic municipal review.");
        }
    }
}
```

---

#### 4.4. Database Persistence: [`ComplaintEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintEntity.java) & [`V3__init_complaints.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V3__init_complaints.sql)

The schema stores each grievance, tracking the assigned handler, its current status, and resolution details:

```sql
CREATE TABLE IF NOT EXISTS citizen_complaint_escalations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    citizen_name VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    severity_level VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    current_handler VARCHAR(50) NOT NULL,
    resolution_notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_cce_severity (severity_level),
    INDEX idx_cce_status (status),
    INDEX idx_cce_handler (current_handler)
);
```

In [`ComplaintEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintEntity.java), Jakarta Persistence maps the entity with automatic timestamp lifecycle callbacks (`@PrePersist` and `@PreUpdate`).

---

#### 4.5. Repository Layer: [`ComplaintRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintRepository.java)

Manages database operations with Payara Server's pooled datasource:
```java
@ApplicationScoped
public class ComplaintRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    @Transactional
    public ComplaintEntity save(ComplaintEntity complaint) {
        if (complaint.getId() == null) {
            em.persist(complaint);
            return complaint;
        } else {
            return em.merge(complaint);
        }
    }

    public List<ComplaintEntity> findAll() {
        return em.createQuery("SELECT c FROM ComplaintEntity c ORDER BY c.createdAt DESC", ComplaintEntity.class)
                .getResultList();
    }
    
    // Additional queries: findBySeverity, findByStatus, findByHandler...
}
```

---

#### 4.6. Service Layer & Chain Assembler: [`ComplaintService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintService.java)

Assembles the chain during startup via `@PostConstruct` and exposes the `processComplaint` workflow:

```java
@ApplicationScoped
public class ComplaintService {

    @Inject
    private ComplaintRepository repository;

    private ComplaintHandler chainRoot;

    @PostConstruct
    public void initChain() {
        // Construct handler pipeline: Local Staff -> Supervisor -> City Manager
        ComplaintHandler localStaff = new LocalStaffHandler();
        ComplaintHandler supervisor = new SupervisorHandler();
        ComplaintHandler cityManager = new CityManagerHandler();

        localStaff.setNextHandler(supervisor);
        supervisor.setNextHandler(cityManager);

        this.chainRoot = localStaff;
    }

    @Transactional
    public ComplaintEntity processComplaint(String citizenName, String description, String severityLevel) {
        // 1. Create domain request
        Complaint domainComplaint = new Complaint(citizenName.trim(), description.trim(), severityLevel.trim());

        // 2. Dispatch through Chain of Responsibility
        if (chainRoot == null) {
            initChain();
        }
        chainRoot.handleComplaint(domainComplaint);

        // 3. Map result to JPA entity and persist
        ComplaintEntity entity = new ComplaintEntity(
                domainComplaint.getCitizenName(),
                domainComplaint.getDescription(),
                domainComplaint.getSeverityLevel(),
                domainComplaint.getStatus(),
                domainComplaint.getCurrentHandler()
        );
        entity.setResolutionNotes(domainComplaint.getResolutionNotes());

        return repository.save(entity);
    }
}
```

---

#### 4.7. Web Presentation & Submission View: [`ComplaintController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintController.java) & [`complaints.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/complaints.xhtml)

* **[`ComplaintController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintController.java):** Captures form inputs (`citizenName`, `description`, `severityLevel`), calls `complaintService.processComplaint()`, renders success banners, and loads complaint history.
* **[`complaints.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/complaints.xhtml):** Jakarta Faces 4.0 template featuring:
  - **Citizen Grievance Submission Form:** Name input, text area, and severity dropdown (Low, Medium, High, Critical).
  - **Live Escalation Architecture Diagram:** Visual badges showing the 3 tiers.
  - **Complaints History Table:** Real-time log showing Complaint ID, Citizen Name, Severity badge (color-coded), Assigned Handler, Resolution Status, and Resolution Notes.

---

### 5. Key Software Engineering Principles Demonstrated

1. **Decoupling Sender and Receiver:**
   The client ([`ComplaintController`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintController.java)) and service ([`ComplaintService`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/complaints/ComplaintService.java)) have zero knowledge of which handler actually processes a given complaint. They simply hand off the request to the head of the chain.
2. **Open / Closed Principle (OCP):**
   New handlers (e.g., `AiTriageHandler`, `EmergencyDispatchHandler`, `RegionalOmbudsmanHandler`) can be inserted into the chain without modifying existing handler classes or frontend submission controllers.
3. **Single Responsibility Principle (SRP):**
   Each concrete handler is responsible exclusively for determining whether a complaint matches its authority tier and applying its specific resolution logic.
4. **Principle of Least Knowledge (Law of Demeter):**
   Each handler interacts solely with its immediate successor (`nextHandler`), without knowing the full chain structure or how many downstream handlers exist.

---


## Part D: Efficient Management of Smart Street Lights (Flyweight Pattern)

### 1. Overview & Problem Context

In a large metropolitan smart city, tens or even hundreds of thousands of smart streetlights are installed across highways, downtown avenues, residential streets, and public parks.

Managing this massive fleet requires the municipal backend to track both technical specifications and live telemetry:
* **Hardware Specifications (Invariant / Intrinsic State):** Model type code, wattage rating, LED semiconductor manufacturer (e.g., Philips Lumileds, Cree, Osram), default firmware version, luminous flux (lumens), and color temperature (Kelvin). These specifications are fixed per model and never change during a lamp's operation.
* **Operational Telemetry (Dynamic / Extrinsic State):** Unique physical pole ID, GPS coordinates (latitude and longitude), current dimming level (0% to 100%), and operational status (`ON`, `OFF`, `DIMMED`, `FAULT`).

#### The Architectural Challenge: Heap Memory Exhaustion
In a naive object-oriented design, every streetlight is modeled as an independent object containing its full specification:
$$\text{Memory per object} \approx 200\text{ bytes} \times 100{,}000\text{ streetlights} \approx 20\text{ MB to }50\text{ MB of duplicate strings and metadata}$$
When scaling to millions of IoT devices across an entire province or state, duplicating the same manufacturer strings and firmware metadata across millions of objects leads to severe memory bloat, high garbage collection (GC) latency, and reduced server throughput.

#### Why the Flyweight Pattern?
The **Flyweight Pattern** (Gang of Four Structural Pattern) optimizes memory by sharing common state among multiple objects:
1. **Intrinsic State:** Extracted into an immutable flyweight class ([`SharedStreetLightProperties`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightProperties.java)).
2. **Flyweight Factory:** A centralized, thread-safe pool ([`SharedStreetLightFactory`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightFactory.java)) creates and caches shared property instances using a `ConcurrentHashMap`.
3. **Extrinsic State:** Kept in lightweight context objects ([`StreetLight`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLight.java)) that store only unique coordinates, pole code, and brightness, holding a single shared reference to the flyweight.

Even if 50,000 streetlights of model `URBAN-LED-PRO-100` are active in memory, only **one single instance** of its hardware specifications exists on the JVM heap.

---

### 2. Architecture & Class Diagram

```mermaid
classDiagram
    direction TB
    class SharedStreetLightProperties {
        -modelType: String
        -wattage: int
        -ledManufacturer: String
        -defaultFirmware: String
        -lumenOutput: int
        -colorTemperatureKelvin: int
        +getModelType() String
        +getWattage() int
        +getLedManufacturer() String
        +getDefaultFirmware() String
        +getLumenOutput() int
        +getColorTemperatureKelvin() int
    }

    class SharedStreetLightFactory {
        -flyweightPool: ConcurrentHashMap~String, SharedStreetLightProperties~
        +init() void
        +getProperties(modelKey: String) SharedStreetLightProperties
        +registerProperties(modelKey: String, props: SharedStreetLightProperties) void
        +getPoolSize() int
        +getAllCachedProperties() Collection~SharedStreetLightProperties~
    }

    class StreetLight {
        -id: Long
        -poleCode: String
        -latitude: Double
        -longitude: Double
        -currentBrightness: int
        -status: String
        -properties: SharedStreetLightProperties
        +calculatePowerConsumption() double
        +setBrightness(brightness: int) void
        +getProperties() SharedStreetLightProperties
    }

    class StreetLightEntity {
        -id: Long
        -poleCode: String
        -latitude: Double
        -longitude: Double
        -currentBrightness: int
        -status: String
        -modelKey: String
    }

    SharedStreetLightFactory o--> SharedStreetLightProperties : manages & caches
    StreetLight --> SharedStreetLightProperties : holds shared reference
    StreetLightEntity ..> StreetLight : mapped to domain object
```

---

### 3. Memory Optimization & Mass Fleet Simulation

#### Memory Comparison: Naive vs. Flyweight
| Metric | Naive Approach (No Flyweight) | Flyweight Pattern (SmartCity360) |
| :--- | :--- | :--- |
| **Objects for 100,000 Lights** | 100,000 heavy specification objects | **Only 4 shared specification objects** |
| **String Buffers Allocated** | 400,000 duplicate strings on heap | **Only 16 unique strings** across all models |
| **Heap Memory Overhead** | $\approx 24.8\text{ MB}$ | $\approx 3.2\text{ MB}$ |
| **Memory Savings** | 0% | **$\approx 85\% - 90\%$ reduction** |

#### Mass Deployment Simulation Sequence
When a municipal operator runs a mass deployment simulation (e.g., 10,000 streetlights of model `URBAN-LED-PRO-100`):

```mermaid
sequenceDiagram
    autonumber
    actor Admin as Municipal Admin / JSF View
    participant Controller as StreetLightController
    participant Service as StreetLightService
    participant Factory as SharedStreetLightFactory (Pool)
    participant Light as StreetLight (10,000 Instances)

    Admin->>Controller: runSimulation(count=10000, model="URBAN-LED-PRO-100")
    Controller->>Service: simulateMassDeployment(10000, "URBAN-LED-PRO-100")
    Service->>Factory: getProperties("URBAN-LED-PRO-100")
    Factory-->>Service: Returns SINGLE cached SharedStreetLightProperties reference
    
    loop 10,000 Streetlight Installations
        Service->>Light: new StreetLight(id, poleCode, lat, lng, brightness, sharedProperties)
    end

    Service->>Service: Calculate fleet power consumption & memory savings %
    Service-->>Controller: Returns SimulationSummary (Time, Power kW, Memory Savings %)
    Controller-->>Admin: Displays analytics dashboard with green KPI metrics
```

---

### 4. File-by-File Implementation Walkthrough

All files for Feature D reside under package `com.smartcity360.streetlights`:

| File | Role in Architecture | Key Responsibility |
| :--- | :--- | :--- |
| [`SharedStreetLightProperties.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightProperties.java) | **Flyweight (Intrinsic State)** | Immutable specification class holding model, wattage, manufacturer, and firmware |
| [`SharedStreetLightFactory.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightFactory.java) | **Flyweight Factory** | Thread-safe `@ApplicationScoped` bean managing the cache of shared hardware profiles |
| [`StreetLight.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLight.java) | **Context / Client Object** | Combines unique pole coordinates with a shared reference to the intrinsic flyweight |
| [`StreetLightEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightEntity.java) | **JPA Entity** | Maps table `smart_streetlights` storing pole code, coordinates, brightness, and `model_key` |
| [`V4__init_streetlights.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V4__init_streetlights.sql) | **Flyway Migration** | Creates schema with indexes on `model_key` and seeds initial city streetlight poles |
| [`StreetLightRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightRepository.java) | **Repository Layer** | Provides JPA `EntityManager` queries for streetlight lookups and updates |
| [`StreetLightService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightService.java) | **Service Layer** | Executes fleet simulations, joins JPA entities with flyweights, and calculates power |
| [`StreetLightController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightController.java) | **JSF Controller** | Jakarta Faces `@Named @RequestScoped` bean binding UI simulator controls |
| [`streetlights.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/streetlights.xhtml) | **Presentation View** | Web UI with interactive fleet simulator, KPI metrics cards, and pole inventory table |

---

#### 4.1. The Intrinsic Flyweight: [`SharedStreetLightProperties.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightProperties.java)

This class is declared `final`, and all its fields are `private final` to guarantee **strict immutability**. Since this object is shared across thousands of concurrent threads and streetlight objects, immutability ensures thread safety without requiring expensive synchronization locks.

```java
package com.smartcity360.streetlights;

import java.io.Serializable;
import java.util.Objects;

public final class SharedStreetLightProperties implements Serializable {

    private static final long serialVersionUID = 1L;

    // Intrinsic state (shared, immutable hardware specification)
    private final String modelType;
    private final int wattage;
    private final String ledManufacturer;
    private final String defaultFirmware;
    private final int lumenOutput;
    private final int colorTemperatureKelvin;

    public SharedStreetLightProperties(String modelType, int wattage, String ledManufacturer,
                                       String defaultFirmware, int lumenOutput, int colorTemperatureKelvin) {
        this.modelType = Objects.requireNonNull(modelType, "modelType must not be null");
        this.wattage = wattage;
        this.ledManufacturer = Objects.requireNonNull(ledManufacturer, "ledManufacturer must not be null");
        this.defaultFirmware = Objects.requireNonNull(defaultFirmware, "defaultFirmware must not be null");
        this.lumenOutput = lumenOutput;
        this.colorTemperatureKelvin = colorTemperatureKelvin;
    }

    // Getters only — no setters to preserve strict immutability
    public String getModelType() { return modelType; }
    public int getWattage() { return wattage; }
    public String getLedManufacturer() { return ledManufacturer; }
    public String getDefaultFirmware() { return defaultFirmware; }
    public int getLumenOutput() { return lumenOutput; }
    public int getColorTemperatureKelvin() { return colorTemperatureKelvin; }
}
```

---

#### 4.2. The Flyweight Factory: [`SharedStreetLightFactory.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightFactory.java)

Manages the lifecycle and caching of intrinsic flyweights using a thread-safe `ConcurrentHashMap`. It is annotated with `@ApplicationScoped`, meaning a single factory instance exists for the entire application.

During `@PostConstruct`, it pre-loads canonical municipal hardware models:
* `URBAN-LED-PRO-100`: 100W, Philips Lumileds, v3.4.1, 12,000 lm, 4,000K.
* `SOLAR-ECO-60`: 60W, Osram Opto, v2.1.0, 7,200 lm, 3,000K.
* `HIGHWAY-LUMEN-250`: 250W, Cree Lighting, v4.0.0, 35,000 lm, 5,000K.
* `PARK-AMBIENT-40`: 40W, Nichia Corporation, v1.8.0, 4,800 lm, 2,700K.

```java
package com.smartcity360.streetlights;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class SharedStreetLightFactory {

    private final ConcurrentHashMap<String, SharedStreetLightProperties> flyweightPool = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        registerProperties("URBAN-LED-PRO-100", new SharedStreetLightProperties(
                "URBAN-LED-PRO-100", 100, "Philips Lumileds", "v3.4.1", 12000, 4000
        ));
        registerProperties("SOLAR-ECO-60", new SharedStreetLightProperties(
                "SOLAR-ECO-60", 60, "Osram Opto", "v2.1.0", 7200, 3000
        ));
        registerProperties("HIGHWAY-LUMEN-250", new SharedStreetLightProperties(
                "HIGHWAY-LUMEN-250", 250, "Cree Lighting", "v4.0.0", 35000, 5000
        ));
        registerProperties("PARK-AMBIENT-40", new SharedStreetLightProperties(
                "PARK-AMBIENT-40", 40, "Nichia Corporation", "v1.8.0", 4800, 2700
        ));
    }

    public SharedStreetLightProperties getProperties(String modelKey) {
        if (modelKey == null || modelKey.isBlank()) {
            modelKey = "URBAN-LED-PRO-100";
        }
        final String resolvedKey = modelKey.trim().toUpperCase();
        // Atomic computeIfAbsent guarantees thread-safe, single-instance creation
        return flyweightPool.computeIfAbsent(resolvedKey, key ->
            new SharedStreetLightProperties(key, 120, "Generic Municipal Standard", "v1.0.0", 11000, 4000)
        );
    }

    public void registerProperties(String modelKey, SharedStreetLightProperties props) {
        flyweightPool.put(modelKey.toUpperCase(), props);
    }

    public int getPoolSize() {
        return flyweightPool.size();
    }
}
```

---

#### 4.3. The Extrinsic Context Client: [`StreetLight.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLight.java)

Represents an individual physical streetlight pole. It holds only the state that is unique to that specific geographic installation, alongside a reference to the shared flyweight.

It provides business logic such as `calculatePowerConsumption()`, which computes real-time power draw by scaling the flyweight's intrinsic wattage rating by the instance's extrinsic dimming percentage:
$$\text{Power Draw (Watts)} = \frac{\text{Intrinsic Wattage} \times \text{Extrinsic Brightness \%}}{100}$$

```java
package com.smartcity360.streetlights;

import java.io.Serializable;
import java.util.Objects;

public class StreetLight implements Serializable {

    // Extrinsic State (unique per physical pole)
    private Long id;
    private String poleCode;
    private Double latitude;
    private Double longitude;
    private int currentBrightness; // 0 to 100%
    private String status;         // "ON", "OFF", "DIMMED", "FAULT"

    // Reference to Shared Intrinsic Flyweight
    private final SharedStreetLightProperties properties;

    public StreetLight(Long id, String poleCode, Double latitude, Double longitude,
                       int currentBrightness, String status, SharedStreetLightProperties properties) {
        this.id = id;
        this.poleCode = poleCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.currentBrightness = Math.max(0, Math.min(100, currentBrightness));
        this.status = (status != null && !status.isBlank()) ? status : "OFF";
        this.properties = Objects.requireNonNull(properties, "SharedStreetLightProperties must not be null");
    }

    public double calculatePowerConsumption() {
        if ("OFF".equalsIgnoreCase(status) || currentBrightness == 0) {
            return 0.0;
        }
        return (properties.getWattage() * currentBrightness) / 100.0;
    }

    public void setBrightness(int brightness) {
        this.currentBrightness = Math.max(0, Math.min(100, brightness));
        if (this.currentBrightness == 0) {
            this.status = "OFF";
        } else if (this.currentBrightness < 100) {
            this.status = "DIMMED";
        } else {
            this.status = "ON";
        }
    }

    // Accessors...
    public SharedStreetLightProperties getProperties() { return properties; }
}
```

---

#### 4.4. Database Persistence: [`StreetLightEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightEntity.java) & [`V4__init_streetlights.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V4__init_streetlights.sql)

In MySQL, normalized database design mirrors the Flyweight pattern: each streetlight row stores its unique coordinates and status, plus a foreign key string (`model_key`) referencing the shared hardware model:

```sql
CREATE TABLE IF NOT EXISTS smart_streetlights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pole_code VARCHAR(50) NOT NULL UNIQUE,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    current_brightness INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OFF',
    model_key VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_ssl_model (model_key),
    INDEX idx_ssl_status (status)
);
```

[`StreetLightEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightEntity.java) maps this table using Jakarta Persistence.

---

#### 4.5. Repository Layer: [`StreetLightRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightRepository.java)

Encapsulates database operations for persisting, querying, and updating streetlight poles:
```java
@ApplicationScoped
public class StreetLightRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    @Transactional
    public StreetLightEntity save(StreetLightEntity entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            return entity;
        } else {
            return em.merge(entity);
        }
    }

    public List<StreetLightEntity> findAll() {
        return em.createQuery("SELECT s FROM StreetLightEntity s ORDER BY s.id ASC", StreetLightEntity.class)
                .getResultList();
    }
}
```

---

#### 4.6. Service Layer & Fleet Simulation: [`StreetLightService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightService.java)

Combines persisted entities with flyweight properties from [`SharedStreetLightFactory`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightFactory.java), and runs high-scale simulations:

```java
@ApplicationScoped
public class StreetLightService implements Serializable {

    @Inject
    private StreetLightRepository repository;

    @Inject
    private SharedStreetLightFactory factory;

    public SimulationSummary simulateMassDeployment(int count, String modelKey) {
        long startTime = System.currentTimeMillis();
        final int targetCount = (count <= 0) ? 1000 : count;

        // 1. Retrieve the SINGLE shared flyweight instance from the factory pool
        SharedStreetLightProperties sharedFlyweight = factory.getProperties(modelKey);

        List<StreetLight> simulatedLights = new ArrayList<>(targetCount);
        double totalFleetPowerWatts = 0.0;

        // 2. Instantiate thousands of streetlight instances referencing the single shared flyweight
        for (int i = 1; i <= targetCount; i++) {
            String poleCode = String.format("SIM-LIGHT-%05d", i);
            double lat = 40.7128 + (i * 0.0001);
            double lng = -74.0060 + (i * 0.0001);
            int brightness = (i % 3 == 0) ? 60 : (i % 5 == 0 ? 0 : 100);
            String status = (brightness == 0) ? "OFF" : (brightness < 100 ? "DIMMED" : "ON");

            StreetLight light = new StreetLight(
                    (long) i, poleCode, lat, lng, brightness, status,
                    sharedFlyweight // <-- Single shared reference across all iterations
            );
            simulatedLights.add(light);
            totalFleetPowerWatts += light.calculatePowerConsumption();
        }

        long executionTimeMs = System.currentTimeMillis() - startTime;
        
        // Approximate heap memory: Naive duplicated spec = ~248 bytes; Flyweight reference = ~32 bytes
        double naiveMemoryBytes = targetCount * 248.0;
        double flyweightMemoryBytes = (targetCount * 32.0) + 248.0;
        double memorySavingsPercent = ((naiveMemoryBytes - flyweightMemoryBytes) / naiveMemoryBytes) * 100.0;

        return new SimulationSummary(targetCount, modelKey, executionTimeMs, totalFleetPowerWatts / 1000.0,
                factory.getPoolSize(), memorySavingsPercent);
    }

    public List<StreetLight> getAllStreetLights() {
        return repository.findAll().stream()
                .map(entity -> new StreetLight(
                        entity.getId(),
                        entity.getPoleCode(),
                        entity.getLatitude(),
                        entity.getLongitude(),
                        entity.getCurrentBrightness(),
                        entity.getStatus(),
                        factory.getProperties(entity.getModelKey()) // Injects shared flyweight
                ))
                .toList();
    }
}
```

---

#### 4.7. Web Presentation & Simulator Dashboard: [`StreetLightController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightController.java) & [`streetlights.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/streetlights.xhtml)

* **[`StreetLightController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLightController.java):** Exposes `runSimulation()` and `deployLight()` action methods, manages model key selections, and calculates fleet analytics.
* **[`streetlights.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/streetlights.xhtml):** Interactive Jakarta Faces 4.0 management console featuring:
  - **Mass Fleet Simulator:** Selectable count (up to 100,000 poles) and hardware model dropdown.
  - **Simulation Analytics Card:** Displays execution time in milliseconds, total fleet power consumption in Kilowatts (kW), shared flyweights count in memory, and the percentage of heap memory saved ($\approx 87\%$).
  - **Physical Deployment Form & Real-time Grid Inventory:** Displays deployed streetlight poles with geographic coordinates, brightness slider values, operational status badges, and hardware specs joined from the flyweight.

---

### 5. Key Software Engineering Principles Demonstrated

1. **Separation of Intrinsic and Extrinsic State:**
   - Invariant, heavy hardware specifications are isolated into [`SharedStreetLightProperties`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightProperties.java).
   - Context-dependent, unique attributes are kept in [`StreetLight`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/StreetLight.java).
2. **Flyweight Factory & Cache Management:**
   Clients never instantiate `SharedStreetLightProperties` directly with `new`. All instances are managed through [`SharedStreetLightFactory`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/streetlights/SharedStreetLightFactory.java), ensuring strict object deduplication.
3. **Thread Safety through Immutability:**
   Flyweight instances have zero mutating methods, allowing thousands of concurrent threads to read them simultaneously without synchronization locks.
4. **Single Responsibility Principle (SRP):**
   - `SharedStreetLightProperties`: Represents hardware specification data.
   - `SharedStreetLightFactory`: Manages flyweight instantiation and caching.
   - `StreetLight`: Encapsulates dynamic operational behavior and power calculations for an individual pole.

---


## Part E: Interpreting City Policies Defined in DSL (Interpreter Pattern)

### 1. Overview & Problem Context

In a smart city municipality, municipal policies, environmental regulations, and automation criteria change constantly based on civic ordinances, seasonal demands, and emergency directives:
* **Nighttime Quiet Hours:** `noise_level > 70 AND hour >= 22`
* **Grid Overload Prevention:** `grid_load > 85 OR ambient_temp > 38`
* **Smog Stagnant Air Restrictions:** `aqi > 150 AND wind_speed < 10`
* **Dynamic Congestion Pricing:** `parking_hour <= 18 AND zone_occupancy > 90`
* **School Zone Radar Alert:** `speed > 25 AND school_hours == 1`

#### The Architectural Challenge: Code Freeze & Redeployment Costs
If these rules are hardcoded directly into Java services (e.g. `if (sensor.getNoise() > 70 && time.getHour() >= 22)`), changing a threshold from `70 dB` to `65 dB` or adding a new environmental condition requires:
1. Modifying Java source code.
2. Recompiling the application `.war` package.
3. Redeploying the artifact to Payara Server.
4. Causing server downtime and bureaucratic release delays.

City administrators, transit planners, and environmental inspectors are non-programmers who need to define and modify municipal policies dynamically using an intuitive **Domain-Specific Language (DSL)**.

#### Why the Interpreter Pattern?
The **Interpreter Pattern** (Gang of Four Behavioral Pattern) defines a grammatical representation for a domain-specific language along with an interpreter engine that evaluates sentences in the language:
1. **Grammar & Common Interface:** An [`Expression`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/Expression.java) interface declaring `boolean interpret(Map<String, Object> context)`.
2. **Terminal Expressions (Leaf Nodes):** [`TerminalExpression`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/TerminalExpression.java) evaluates elementary comparisons between a sensor metric variable and a threshold (e.g. `noise_level > 70`).
3. **Non-Terminal Expressions (Branch Nodes):** [`NonTerminalExpression`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/NonTerminalExpression.java) combines sub-expressions using logical conjunctions (`AND`, `OR`).
4. **Abstract Syntax Tree (AST):** Complex policies are parsed into recursive AST trees. Evaluating the root expression against live sensor telemetry (`Map<String, Object> context`) automatically evaluates the entire rule tree.

---

### 2. Architecture & Class Diagram

```mermaid
classDiagram
    direction TB
    class Expression {
        <<interface>>
        +interpret(context: Map~String, Object~) boolean
    }

    class TerminalExpression {
        -variableName: String
        -operator: String
        -targetValue: String
        +parse(expression: String)$ TerminalExpression
        +interpret(context: Map~String, Object~) boolean
    }

    class NonTerminalExpression {
        -leftExpression: Expression
        -rightExpression: Expression
        -operator: String
        +interpret(context: Map~String, Object~) boolean
        +getLeftExpression() Expression
        +getRightExpression() Expression
    }

    class PolicyRuleEntity {
        -id: Long
        -ruleName: String
        -ruleExpression: String
        -description: String
    }

    class PolicyInterpreterService {
        -repository: PolicyRuleRepository
        +buildExpressionTree(dslExpression: String) Expression
        +evaluateRule(ruleName: String, context: Map~String, Object~) PolicyEvaluationResult
        +evaluateExpression(expression: String, context: Map~String, Object~) PolicyEvaluationResult
        +evaluateAllRules(context: Map~String, Object~) List~PolicyEvaluationResult~
    }

    Expression <|.. TerminalExpression : implements (Leaf)
    Expression <|.. NonTerminalExpression : implements (Branch)
    NonTerminalExpression o--> Expression : left & right subtrees
    PolicyInterpreterService --> Expression : builds & interprets
    PolicyInterpreterService --> PolicyRuleEntity : loads rules from DB
```

---

### 3. Abstract Syntax Tree (AST) & Execution Flow

#### AST Structure for Compound Policy
Consider the municipal rule:
$$\text{NOISE\_QUIET\_HOURS} = (\text{noise\_level} > 70 \ \mathbf{AND}\ \text{hour} \ge 22)$$

The DSL parser translates this string into the following Abstract Syntax Tree:

```mermaid
graph TD
    Root["NonTerminalExpression (AND)"]
    Left["TerminalExpression: noise_level > 70"]
    Right["TerminalExpression: hour >= 22"]

    Root --> Left
    Root --> Right
```

For compound policies such as:
$$(\text{grid\_load} > 85 \ \mathbf{AND}\ \text{ambient\_temp} > 38) \ \mathbf{OR}\ \text{emergency\_override} == \text{true}$$

The AST evaluates recursively:
```mermaid
graph TD
    OrNode["NonTerminalExpression (OR)"]
    AndNode["NonTerminalExpression (AND)"]
    OverrideNode["TerminalExpression: emergency_override == true"]
    LoadNode["TerminalExpression: grid_load > 85"]
    TempNode["TerminalExpression: ambient_temp > 38"]

    OrNode --> AndNode
    OrNode --> OverrideNode
    AndNode --> LoadNode
    AndNode --> TempNode
```

#### Evaluation Pipeline Sequence
```mermaid
sequenceDiagram
    autonumber
    actor Admin as Policy Officer / JSF View
    participant Controller as PolicyController
    participant Service as PolicyInterpreterService
    participant AST as NonTerminalExpression (Root)
    participant Term1 as TerminalExpression (noise_level > 70)
    participant Term2 as TerminalExpression (hour >= 22)
    participant DB as MySQL (policy_rules)

    Admin->>Controller: evaluateRule("NOISE_QUIET_HOURS")
    Controller->>Service: evaluateRule("NOISE_QUIET_HOURS", context)
    Service->>DB: findByRuleName("NOISE_QUIET_HOURS")
    DB-->>Service: ruleExpression = "noise_level > 70 AND hour >= 22"
    Service->>Service: buildExpressionTree("noise_level > 70 AND hour >= 22")
    Service->>AST: interpret(context)
    
    AST->>Term1: interpret(context)
    Note over Term1: context.get("noise_level") = 75.0 > 70 -> TRUE
    Term1-->>AST: true

    AST->>Term2: interpret(context)
    Note over Term2: context.get("hour") = 23 >= 22 -> TRUE
    Term2-->>AST: true

    AST-->>Service: true AND true -> TRUE (TRIGGERED)
    Service-->>Controller: Returns PolicyEvaluationResult(triggered=true)
    Controller-->>Admin: Renders Triggered Alert Badge & Explanation
```

---

### 4. File-by-File Implementation Walkthrough

All files for Feature E reside under package `com.smartcity360.policies`:

| File | Role in Architecture | Key Responsibility |
| :--- | :--- | :--- |
| [`Expression.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/Expression.java) | **Component Interface** | Declares `boolean interpret(Map<String, Object> context)` common to all AST nodes |
| [`TerminalExpression.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/TerminalExpression.java) | **Leaf AST Node** | Evaluates atomic comparisons (`>`, `<`, `>=`, `<=`, `==`, `!=`) against sensor telemetry |
| [`NonTerminalExpression.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/NonTerminalExpression.java) | **Composite AST Node** | Evaluates logical conjunctions (`AND`, `OR`) recursively across child subtrees |
| [`PolicyRuleEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyRuleEntity.java) | **JPA Entity** | Maps table `policy_rules` in MySQL storing rule names, expressions, and descriptions |
| [`V5__init_policies.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V5__init_policies.sql) | **Flyway Migration** | Creates schema with unique rule name index and seeds sample municipal policy rules |
| [`PolicyRuleRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyRuleRepository.java) | **Repository Layer** | Provides JPA `EntityManager` operations for loading, saving, and deleting rules |
| [`PolicyInterpreterService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyInterpreterService.java) | **Service Layer** | Parses raw DSL text into AST trees and evaluates real-time sensor context |
| [`PolicyController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyController.java) | **JSF Controller** | Jakarta Faces `@Named @RequestScoped` bean binding UI sensor inputs and workbench actions |
| [`policies.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/policies.xhtml) | **Presentation View** | Web UI with interactive sensor telemetry simulator, DSL evaluation cards, and rules table |

---

#### 4.1. The Component Interface: [`Expression.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/Expression.java)

The foundation of the Interpreter Pattern. Every node in the syntax tree (both terminals and non-terminals) implements this interface:

```java
package com.smartcity360.policies;

import java.util.Map;

public interface Expression {

    /**
     * Interprets the expression against the provided dynamic context.
     *
     * @param context Key-value map representing sensor variables, telemetry, and environment metrics.
     * @return true if the rule condition evaluates to true, false otherwise.
     */
    boolean interpret(Map<String, Object> context);
}
```

---

#### 4.2. The Leaf AST Node: [`TerminalExpression.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/TerminalExpression.java)

Responsible for evaluating atomic variable comparisons. It extracts the variable name, comparison operator, and target literal:
* Supported operators: `>`, `<`, `>=`, `<=`, `==`, `!=`, `=`.
* Handles numerical comparisons (parsing `Double`, `Integer`) as well as string/boolean equality.

```java
package com.smartcity360.policies;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TerminalExpression implements Expression {

    private static final Pattern COMPARISON_PATTERN =
            Pattern.compile("^\\s*([a-zA-Z0-9_.]+)\\s*(>=|<=|==|!=|>|<|=)\\s*(.+?)\\s*$");

    private final String variableName;
    private final String operator;
    private final String targetValue;

    public TerminalExpression(String variableName, String operator, String targetValue) {
        this.variableName = Objects.requireNonNull(variableName, "variableName must not be null").trim();
        this.operator = Objects.requireNonNull(operator, "operator must not be null").trim();
        this.targetValue = Objects.requireNonNull(targetValue, "targetValue must not be null").trim();
    }

    public static TerminalExpression parse(String expression) {
        Matcher matcher = COMPARISON_PATTERN.matcher(expression.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid terminal comparison syntax: '" + expression + "'");
        }
        return new TerminalExpression(matcher.group(1), matcher.group(2), matcher.group(3));
    }

    @Override
    public boolean interpret(Map<String, Object> context) {
        if (context == null || !context.containsKey(variableName)) {
            return false;
        }

        Object rawContextValue = context.get(variableName);
        if (rawContextValue == null) return false;

        Double contextNum = tryParseDouble(rawContextValue);
        Double targetNum = tryParseDouble(targetValue);

        // Numerical comparison if both operands are numeric
        if (contextNum != null && targetNum != null) {
            return compareNumbers(contextNum, targetNum, operator);
        }

        // Textual / Boolean fallback comparison
        return compareStrings(String.valueOf(rawContextValue), targetValue, operator);
    }

    private boolean compareNumbers(double actual, double target, String op) {
        return switch (op) {
            case ">"  -> actual > target;
            case "<"  -> actual < target;
            case ">=" -> actual >= target;
            case "<=" -> actual <= target;
            case "==", "=" -> Math.abs(actual - target) < 1e-6;
            case "!=" -> Math.abs(actual - target) >= 1e-6;
            default   -> false;
        };
    }
}
```

---

#### 4.3. The Composite AST Node: [`NonTerminalExpression.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/NonTerminalExpression.java)

Combines two child `Expression` nodes using logical conjunctions (`AND`, `OR`). When `interpret()` is called, it recursively evaluates both subtrees:

```java
package com.smartcity360.policies;

import java.util.Map;
import java.util.Objects;

public class NonTerminalExpression implements Expression {

    private final Expression leftExpression;
    private final Expression rightExpression;
    private final String operator; // "AND", "OR"

    public NonTerminalExpression(Expression leftExpression, String operator, Expression rightExpression) {
        this.leftExpression = Objects.requireNonNull(leftExpression, "leftExpression must not be null");
        this.operator = Objects.requireNonNull(operator, "operator must not be null").trim().toUpperCase();
        this.rightExpression = Objects.requireNonNull(rightExpression, "rightExpression must not be null");

        if (!"AND".equals(this.operator) && !"OR".equals(this.operator)) {
            throw new IllegalArgumentException("Unsupported logical operator: '" + operator + "'. Must be 'AND' or 'OR'.");
        }
    }

    @Override
    public boolean interpret(Map<String, Object> context) {
        return switch (operator) {
            case "AND" -> leftExpression.interpret(context) && rightExpression.interpret(context);
            case "OR"  -> leftExpression.interpret(context) || rightExpression.interpret(context);
            default    -> throw new UnsupportedOperationException("Unsupported operator: " + operator);
        };
    }
}
```

---

#### 4.4. Database Persistence: [`PolicyRuleEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyRuleEntity.java) & [`V5__init_policies.sql`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/resources/db/migration/V5__init_policies.sql)

The schema stores municipal rules in plain text DSL format:

```sql
CREATE TABLE IF NOT EXISTS policy_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_name VARCHAR(100) NOT NULL UNIQUE,
    rule_expression TEXT NOT NULL,
    description VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_pr_name (rule_name)
);
```

[`PolicyRuleEntity.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyRuleEntity.java) maps this table using Jakarta Persistence annotations.

---

#### 4.5. Repository Layer: [`PolicyRuleRepository.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyRuleRepository.java)

Manages database queries using Payara Server's pooled datasource:
```java
@ApplicationScoped
public class PolicyRuleRepository {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    public Optional<PolicyRuleEntity> findByRuleName(String ruleName) {
        if (ruleName == null || ruleName.isBlank()) {
            return Optional.empty();
        }
        return em.createQuery("SELECT r FROM PolicyRuleEntity r WHERE r.ruleName = :name", PolicyRuleEntity.class)
                .setParameter("name", ruleName.trim())
                .getResultStream()
                .findFirst();
    }

    public List<PolicyRuleEntity> findAll() {
        return em.createQuery("SELECT r FROM PolicyRuleEntity r ORDER BY r.id ASC", PolicyRuleEntity.class)
                .getResultList();
    }
}
```

---

#### 4.6. Service Layer & AST Parser: [`PolicyInterpreterService.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyInterpreterService.java)

This service tokenizes raw DSL strings and builds the recursive AST. It respects operator precedence (`OR` split first, then `AND`, then terminal comparisons) and evaluates stored or ad-hoc expressions against live sensor telemetry:

```java
@ApplicationScoped
public class PolicyInterpreterService implements Serializable {

    @Inject
    private PolicyRuleRepository repository;

    public Expression buildExpressionTree(String dslExpression) {
        String conditionPart = extractCondition(dslExpression.trim());
        return parseExpression(conditionPart);
    }

    private Expression parseExpression(String expression) {
        String trimmed = expression.trim();

        // 1. Split on OR (lowest precedence)
        int orIndex = findTopLevelOperator(trimmed, "OR");
        if (orIndex != -1) {
            String leftStr = trimmed.substring(0, orIndex).trim();
            String rightStr = trimmed.substring(orIndex + 2).trim();
            return new NonTerminalExpression(parseExpression(leftStr), "OR", parseExpression(rightStr));
        }

        // 2. Split on AND (higher precedence)
        int andIndex = findTopLevelOperator(trimmed, "AND");
        if (andIndex != -1) {
            String leftStr = trimmed.substring(0, andIndex).trim();
            String rightStr = trimmed.substring(andIndex + 3).trim();
            return new NonTerminalExpression(parseExpression(leftStr), "AND", parseExpression(rightStr));
        }

        // 3. Leaf Node: Parse terminal comparison (e.g., "noise_level > 70")
        return TerminalExpression.parse(trimmed);
    }

    public PolicyEvaluationResult evaluateRule(String ruleName, Map<String, Object> sensorContext) {
        PolicyRuleEntity rule = repository.findByRuleName(ruleName)
                .orElseThrow(() -> new IllegalArgumentException("Policy rule not found: " + ruleName));

        Expression ast = buildExpressionTree(rule.getRuleExpression());
        boolean triggered = ast.interpret(sensorContext);

        return new PolicyEvaluationResult(
                rule.getRuleName(),
                rule.getRuleExpression(),
                triggered,
                rule.getDescription(),
                sensorContext
        );
    }
}
```

---

#### 4.7. Web Presentation & Policy Workbench: [`PolicyController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyController.java) & [`policies.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/policies.xhtml)

* **[`PolicyController.java`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/PolicyController.java):** Binds simulated sensor values (`noiseLevel = 75.0`, `hour = 23`, `gridLoad = 88.0`, `ambientTemp = 32.5`, `aqi = 165`), assembles the sensor telemetry context map, triggers rule evaluations, and manages rule creation/deletion.
* **[`policies.xhtml`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/webapp/policies.xhtml):** Interactive Jakarta Faces 4.0 policy workbench featuring:
  - **Live Sensor Telemetry Simulator:** Real-time sliders and number inputs for noise (dB), hour of day, grid load (%), temperature (°C), AQI, wind speed, and traffic speed.
  - **Rule Evaluation Console:** Dropdown selector to evaluate stored policies or test custom ad-hoc DSL expressions.
  - **Trigger Verdict Card:** Real-time visual feedback badge (`TRIGGERED - POLICY ACTION REQUIRED` in red or `NORMAL - CONDITIONS NOT MET` in green) with detailed variable breakdown.
  - **Municipal Policy Rules Registry:** Data table displaying stored rules, DSL expressions, descriptions, and evaluation actions.

---

### 5. Key Software Engineering Principles Demonstrated

1. **Open / Closed Principle (OCP):**
   - New grammar expressions (e.g. `NOT`, `BETWEEN`, `IN`) can be added by implementing [`Expression`](file:///D:/Software%20EN/SubjectRelated/OODP2/FinalProject/src/main/java/com/smartcity360/policies/Expression.java) without modifying existing terminal or non-terminal classes.
   - New municipal policies can be defined, tested, and stored at runtime without changing or recompiling Java code.
2. **Single Responsibility Principle (SRP):**
   - `TerminalExpression`: Evaluates atomic comparisons against context variables.
   - `NonTerminalExpression`: Combines expressions with boolean logic.
   - `PolicyInterpreterService`: Parses DSL strings and builds AST expression trees.
   - `PolicyRuleRepository`: Handles database queries.
3. **Recursive Composition (Composite Structure within Interpreter):**
   The AST is an in-memory composite structure where non-terminal nodes contain child `Expression` nodes, allowing arbitrarily complex, nested boolean logic to evaluate cleanly with a single call to `root.interpret(context)`.
4. **Decoupling Business Rules from Application Code:**
   Civic regulations are externalized into readable DSL text stored in MySQL, eliminating application rebuild cycles and server downtime.

---
