package com.nttdata.bootcamp.yanki.config;

import java.time.Clock;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Beans de infraestructura: reloj y tópicos que publica este servicio. */
@Configuration
public class AppConfig {

  /** Reloj del sistema (inyectable para pruebas). */
  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }

  /** Solicitudes de vinculación con tarjeta de débito. */
  @Bean
  public NewTopic cardLinkRequestsTopic(@Value("${kafka.topics.card-link-requests}") String name) {
    return TopicBuilder.name(name).partitions(1).replicas(1).build();
  }
}
