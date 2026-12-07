# FHIR Mapper Service

## Overview
The FHIR Mapper Service is a critical component of the MDT Labs Core Platform that handles the transformation and mapping of healthcare data between the platform's internal data model and the FHIR (Fast Healthcare Interoperability Resources) standard. This service ensures seamless integration with other healthcare systems and compliance with healthcare interoperability standards.

## Technologies Used
- Java 21
- Spring Boot 3.2.1
- HAPI FHIR 6.2.2
- PostgreSQL Database
- Spring Data JPA
- Spring Cloud
- SpringDoc OpenAPI (Swagger)
- JUnit 5 & Mockito for Testing
- JaCoCo for Code Coverage
- Lombok
- ModelMapper
- Docker

## Prerequisites
- Java 21 or higher
- Maven 3.6 or higher
- PostgreSQL 12 or higher
- Docker and Docker Compose (for containerized deployment)

## Project Structure
```
fhir-mapper/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/mdtlabs/coreplatform/fhirmapper/
│   │   │       ├── assessment/         # Assessment data mapping
│   │   │       ├── bplog/             # Blood pressure log mapping
│   │   │       ├── glucoselog/        # Glucose log mapping
│   │   │       ├── hiv/               # HIV-related mapping
│   │   │       ├── immunisation/      # Immunization data mapping
│   │   │       ├── labtest/           # Lab test results mapping
│   │   │       ├── medicalreview/     # Medical review mapping
│   │   │       ├── patient/           # Patient data mapping
│   │   │       ├── prescription/      # Prescription mapping
│   │   │       ├── screening/         # Screening data mapping
│   │   │       └── common/            # Shared utilities
│   │   └── resources/
│   └── test/
├── pom.xml
└── Dockerfile
```

## Setup & Build Instructions

1. Clone the repository
2. Configure the environment variables (see Configuration section)
3. Build the project:
   ```bash
   mvn clean install
   ```

## Running the Application

### Local Development
1. Ensure PostgreSQL is running
2. Configure environment variables
3. Run the application:
   ```bash
   mvn spring-boot:run
   ```

### Docker Deployment
1. Build and run using Docker:
   ```bash
   docker build -t fhir-mapper .
   docker run -p 8080:8080 fhir-mapper
   ```

## Configuration

### Environment Variables
Key environment variables include:
- Database configuration (URL, username, password)
- FHIR server configuration
- Service endpoints
- Security settings

## API Documentation
The service exposes REST APIs for FHIR resource mapping. API documentation is available through Swagger UI when the application is running:

```
http://localhost:8080/swagger-ui.html
```

## Key Features
- Patient data mapping to FHIR resources
- Medical review data transformation
- Lab test results mapping
- Prescription data conversion
- Assessment data mapping
- Blood pressure and glucose log mapping
- HIV and immunization data mapping
- Screening data transformation

## Integration Points
- Common Service (shared utilities)
- FHIR Server
- User Service
- Patient Service
- Lab Service
- Medical Review Service

## Testing

### Running Tests
```bash
# Run all tests
mvn test

# Run tests with coverage report
mvn verify
```

### Test Coverage
JaCoCo is configured to generate code coverage reports. Reports can be found in:
```
target/site/jacoco/
```

## Security
- JWT-based authentication
- Role-based access control
- Secure data handling
- Environment-specific security configurations

## Monitoring and Management
- Spring Boot Actuator endpoints for monitoring
- Health check endpoints
- Metrics collection

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) first; commits are signed off under the DCO.
1. Follow the existing code style
2. Write unit tests for new features
3. Update documentation as needed
4. Submit pull requests with clear descriptions

## Support
For support, contact [Support Email]

```markdown
# FHIR Mapper Microservice

The `fhirmapper` microservice handles all transformations between the application's internal domain objects and HL7 FHIR-compliant structures. It acts as a translator for requests and responses to/from the FHIR server.

---

## 🔧 Tech Stack

- Java 21
- Spring Boot 3.2.0
- Maven
- Docker
- HAPI FHIR structures (non-JPA)
- Swagger + Actuator

---

## 📦 Features

- Converts internal DTOs to FHIR-compliant JSON/XML
- Translates mobile data into FHIR structure
- Sends requests to FHIR server (via REST or Feign)
- Handles patient, related person, and other FHIR resource mappings

---

## 🚀 Running the Service

### Build

```bash
mvn clean package
