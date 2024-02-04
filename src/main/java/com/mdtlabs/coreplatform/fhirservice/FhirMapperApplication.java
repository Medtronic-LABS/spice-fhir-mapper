package com.mdtlabs.coreplatform.fhirservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * <p>
 * Fhir mapping based operation performed in this service.
 * </p>
 *
 * @author Nandhakumar created on Feb p5, 2024.
 */
@EnableFeignClients
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class FhirMapperApplication {

    public static void main(String[] args) {
        SpringApplication.run(FhirMapperApplication.class, args);
    }

}
