package com.nttdata.bootcamp.yanki;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Monedero móvil Yanki (se comunica con otros servicios solo por Kafka). */
@SpringBootApplication
public class YankiServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(YankiServiceApplication.class, args);
  }
}
