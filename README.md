# Spring Batch Multithreading & Cloud

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2-6DB33F?logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Batch](https://img.shields.io/badge/Spring_Batch-5.x-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-batch)
[![Gradle](https://img.shields.io/badge/Gradle-8.x-02303A?logo=gradle&logoColor=white)](https://gradle.org/)
[![H2](https://img.shields.io/badge/H2-Database-4479A1?logo=h2&logoColor=white)](https://www.h2database.com/)
[![AWS S3 / MinIO](https://img.shields.io/badge/S3-MinIO_Compatible-FF4F4F?logo=minio&logoColor=white)](https://min.io/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://www.docker.com/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A **Spring Batch** demo application with **partitioned, multi-threaded** CSV processing and **S3-compatible storage** (AWS S3 or MinIO). Run the whole stack with a single Docker command.

---

## Features

- **Partitioned batch jobs** — master step splits work by CSV line ranges; slave steps run in parallel.
- **Multi-threaded processing** — configurable thread pool (`TaskExecutorPartitionHandler`) for faster ingestion.
- **S3 / MinIO support** — read input from `s3://bucket/key` via Spring Cloud AWS; path-style access for MinIO.
- **One-command run** — `docker compose up` starts the app and MinIO; bucket and sample CSV are created automatically.
- **REST API** — trigger jobs via `POST /api/jobs/csv-to-db` and `POST /api/jobs/csv-to-db-partitioned`.
- **Flexible input** — without the `minio` profile, CSV is read from classpath; with `minio`, from S3/MinIO.
- **H2 in-memory** — no external DB required for local or Docker runs; schema and Spring Batch metadata created on startup.

---

## Architecture

```mermaid
flowchart LR
    subgraph Input
        CSV[CSV file]
        S3[(S3 / MinIO)]
    end

    subgraph App["Spring Boot App"]
        API[REST API]
        Master[Master Step]
        Partitioner[Partitioner]
        Slave1[Slave 1]
        Slave2[Slave 2]
        SlaveN[Slave N]
        Writer[(H2)]
    end

    CSV --> Partitioner
    S3 --> Partitioner
    API --> Master
    Master --> Partitioner
    Partitioner --> Slave1
    Partitioner --> Slave2
    Partitioner --> SlaveN
    Slave1 --> Writer
    Slave2 --> Writer
    SlaveN --> Writer
```

- **Partitioner** splits the CSV into line ranges (e.g. by `grid-size`).
- **Master step** launches **slave steps** in parallel; each slave reads its partition via step-scoped reader.
- **Writer** inserts into H2; job metadata is stored in Spring Batch tables.

---

## Quick Start

### Local (no MinIO)

```bash
./gradlew bootRun
```

Uses classpath CSV: `src/main/resources/data/products.csv`.

### With MinIO (local)

1. Start MinIO (e.g. `docker run -p 9000:9000 -p 9001:9001 minio/minio server /data --console-address ":9001"`).
2. Create bucket `mybucket` and upload `data/products.csv` (or use the app with `minio` profile and let it create bucket/upload sample — see config).
3. Run: `./gradlew bootRun --args='--spring.profiles.active=minio'`.

### One-command: App + MinIO (Docker)

```bash
docker compose up --build
```

- **App:** [http://localhost:8081](http://localhost:8081)  
- **MinIO Console:** [http://localhost:9001](http://localhost:9001) (minioadmin / minioadmin)

The app creates the bucket and uploads the sample CSV on startup. Then trigger a job:

```bash
# Single-threaded job
curl -X POST http://localhost:8081/api/jobs/csv-to-db

# Partitioned (multi-threaded) job
curl -X POST http://localhost:8081/api/jobs/csv-to-db-partitioned
```

---

## API

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/jobs/csv-to-db` | Run single-threaded CSV → DB job |
| `POST` | `/api/jobs/csv-to-db-partitioned` | Run partitioned (multi-threaded) CSV → DB job |

Response example: `{"jobName":"csvToDbPartitionedJob","status":"COMPLETED"}`.

---

## Configuration

| Property | Default | Description |
|----------|---------|-------------|
| `batch.csv.path` | `classpath:data/products.csv` | Input CSV (classpath or `s3://bucket/key`) |
| `batch.partition.grid-size` | `4` | Number of partitions (parallel threads) |
| `batch.s3.bucket` | `mybucket` | S3/MinIO bucket (profile `minio`) |
| `batch.s3.input-key` | `data/products.csv` | Object key for input CSV |
| `spring.cloud.aws.endpoint` | `http://localhost:9000` | S3 endpoint (override in Docker to `http://minio:9000`) |

For production, set credentials and endpoint via environment variables; do not commit secrets.

---

## Project Structure

```
src/main/java/.../batch/
├── BatchApplication.java
├── config/
│   ├── BatchConfig.java
│   ├── CsvLinePartitioner.java
│   ├── CsvPartitioningJobConfig.java
│   ├── CsvToDbJobConfig.java
│   ├── MinIOInitializer.java      # Creates bucket + uploads sample CSV (profile: minio)
│   ├── PartitionedCsvItemReader.java
│   └── SimpleJobConfig.java
├── controller/
│   └── JobTriggerController.java
└── dto/
    ├── ProductInput.java
    └── ProductOutput.java
```

---

## License

[MIT](LICENSE)
