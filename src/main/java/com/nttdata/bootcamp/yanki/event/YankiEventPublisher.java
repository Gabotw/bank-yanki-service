package com.nttdata.bootcamp.yanki.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.reactivex.rxjava3.core.Completable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publica en Kafka las solicitudes de yanki-service. */
@Component
public class YankiEventPublisher {

  private final KafkaTemplate<String, String> kafkaTemplate;
  private final ObjectMapper objectMapper;
  private final String movementRequestsTopic;
  private final String cardLinkRequestsTopic;

  /** Crea el publicador con los tópicos externalizados en el config-server. */
  public YankiEventPublisher(
      KafkaTemplate<String, String> kafkaTemplate,
      ObjectMapper objectMapper,
      @Value("${kafka.topics.movement-requests}") String movementRequestsTopic,
      @Value("${kafka.topics.card-link-requests}") String cardLinkRequestsTopic) {
    this.kafkaTemplate = kafkaTemplate;
    this.objectMapper = objectMapper;
    this.movementRequestsTopic = movementRequestsTopic;
    this.cardLinkRequestsTopic = cardLinkRequestsTopic;
  }

  /** Pide a account-service un cargo o abono en la cuenta vinculada. */
  public Completable requestMovement(AccountMovementRequestEvent event) {
    return send(movementRequestsTopic, event.requestId(), event);
  }

  /** Pide a debit-card-service validar la tarjeta a vincular. */
  public Completable requestCardLink(CardLinkRequestEvent event) {
    return send(cardLinkRequestsTopic, event.requestId(), event);
  }

  private Completable send(String topic, String key, Object event) {
    return Completable.defer(
        () ->
            Completable.fromCompletionStage(
                kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event))));
  }
}
