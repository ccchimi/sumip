package com.sumip.contabilidad;

import com.sumip.contabilidad.config.EmisorProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(EmisorProperties.class)
public class ContabilidadApplication {
    public static void main(String[] args) {
        SpringApplication.run(ContabilidadApplication.class, args);
    }
}
