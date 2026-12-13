package com.nttdata.bootcamp.yanki.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.yanki.service.WalletService;
import com.nttdata.bootcamp.yanki.service.YankiPaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.reactivex.rxjava3.core.Completable;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class YankiKafkaAdaptersTest {

  private final ObjectMapper mapper = new ObjectMapper();

  @Test
  @SuppressWarnings("unchecked")
  void publisherSendsToTopics() {
    KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
    when(template.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.completedFuture(null));
    YankiEventPublisher publisher = new YankiEventPublisher(template, mapper, "mov", "links");

    publisher.requestMovement(new AccountMovementRequestEvent("y1:DEBIT", "YANKI", List.of("a1"),
        "DEBIT", BigDecimal.ONE)).test().assertComplete();
    publisher.requestCardLink(new CardLinkRequestEvent("r1", "999", "4213")).test()
        .assertComplete();

    verify(template).send(eq("mov"), eq("y1:DEBIT"), anyString());
    verify(template).send(eq("links"), eq("r1"), anyString());
  }

  @Test
  void listenersFilterBySource() throws Exception {
    WalletService walletService = mock(WalletService.class);
    YankiPaymentService paymentService = mock(YankiPaymentService.class);
    when(walletService.applyLinkResult(any())).thenReturn(Completable.complete());
    when(paymentService.applyMovementResult(any())).thenReturn(Completable.complete());
    YankiListeners listeners = new YankiListeners(mapper, walletService, paymentService);

    listeners.onCardLinkResult(mapper.writeValueAsString(
        new CardLinkResultEvent("r1", "999", "4213", "LINKED", "a1", null)));
    listeners.onMovementResult(mapper.writeValueAsString(
        new AccountMovementResultEvent("y1:DEBIT", "YANKI", "APPROVED", "a1", null)));
    listeners.onMovementResult(mapper.writeValueAsString(
        new AccountMovementResultEvent("p1", "DEBIT_CARD", "APPROVED", "a1", null)));
    listeners.onMovementResult("no-json");

    verify(walletService).applyLinkResult(any());
    verify(paymentService, times(1)).applyMovementResult(any());
  }
}
