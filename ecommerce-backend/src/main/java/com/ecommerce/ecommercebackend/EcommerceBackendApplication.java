package com.ecommerce.ecommercebackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableJpaAuditing          // Active les @CreatedDate / @LastModifiedDate dans BaseEntity
@EnableAsync                // Active @Async pour l'envoi d'emails en arrière-plan
@EnableScheduling           // Active @Scheduled pour les tâches planifiées (nettoyage tokens, etc.)
public class EcommerceBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcommerceBackendApplication.class, args);
    }
}
