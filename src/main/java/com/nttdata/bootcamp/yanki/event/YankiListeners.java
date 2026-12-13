package com.nttdata.bootcamp.yanki.event;

import com.nttdata.bootcamp.yanki.service.WalletService;
import com.nttdata.bootcamp.yanki.service.YankiPaymentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consumidores Kafka de yanki-service. */
@Slf4j
@Component
@RequiredArgsConstructor
public class YankiListeners {

  private static final String SOURCE = "YANKI";

  private final ObjectMapper objectMapper;
  private final WalletService walletService;
  private final YankiPaymentService paymentService;

  /** Respuesta de debit-card-service a la vinculación. */
  @KafkaListener(topics = "${kafka.topics.card-link-results}")
  public void onCardLinkResult(String payload) {
    read(payload, CardLinkResultEvent.class)
        .ifPresent(event -> walletService.applyLinkResult(event).blockingAwait());
  }

  /** Resultado de cargos/abonos en cuentas vinculadas. */
  @KafkaListener(topics = "${kafka.topics.movement-results}")
  public void onMovementResult(String payload) {
    read(payload, AccountMovementResultEvent.class)
        .filter(event -> SOURCE.equals(event.source()))
        .ifPresent(event -> paymentService.applyMovementResult(event).blockingAwait());
  }

  private <T> Optional<T> read(String payload, Class<T> type) {
    try {
      return Optional.of(objectMapper.readValue(payload, type));
    } catch (JsonProcessingException ex) {
      log.error("Mensaje inválido descartado ({}): {}", type.getSimpleName(), ex.getMessage());
      return Optional.empty();
    }
  }
}
