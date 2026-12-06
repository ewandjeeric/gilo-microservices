package com.gilo.passerelle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Passerelle d'API GILO (Spring Cloud Gateway). Les routes sont décrites dans application.yml. */
@SpringBootApplication
public class PasserelleApplication {

    public static void main(String[] args) {
        SpringApplication.run(PasserelleApplication.class, args);
    }
}
