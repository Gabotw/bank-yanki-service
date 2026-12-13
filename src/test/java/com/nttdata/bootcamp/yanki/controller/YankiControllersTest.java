package com.nttdata.bootcamp.yanki.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.yanki.dto.LinkCardRequest;
import com.nttdata.bootcamp.yanki.dto.WalletRequest;
import com.nttdata.bootcamp.yanki.dto.WalletResponse;
import com.nttdata.bootcamp.yanki.dto.WalletUpdateRequest;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentRequest;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentResponse;
import com.nttdata.bootcamp.yanki.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.yanki.model.DocumentType;
import com.nttdata.bootcamp.yanki.model.LinkStatus;
import com.nttdata.bootcamp.yanki.model.YankiPaymentStatus;
import com.nttdata.bootcamp.yanki.service.WalletService;
import com.nttdata.bootcamp.yanki.service.YankiPaymentService;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(controllers = {WalletController.class, YankiPaymentController.class})
class YankiControllersTest {

  @Autowired private WebTestClient web;
  @MockBean private WalletService walletService;
  @MockBean private YankiPaymentService paymentService;

  private final WalletResponse wallet = new WalletResponse("w1", DocumentType.DNI, "12345678",
      "999111222", "a@b.com", BigDecimal.ZERO, LinkStatus.NONE, null, null);
  private final YankiPaymentResponse payment = new YankiPaymentResponse("y1", "999111222",
      "988777666", BigDecimal.ONE, YankiPaymentStatus.COMPLETED, null, null);

  @Test
  void endpoints() {
    when(walletService.findAll()).thenReturn(Flowable.just(wallet));
    when(walletService.findByPhone("999111222")).thenReturn(Single.just(wallet));
    when(walletService.create(any(WalletRequest.class))).thenReturn(Single.just(wallet));
    when(walletService.update(eq("999111222"), any(WalletUpdateRequest.class)))
        .thenReturn(Single.just(wallet));
    when(walletService.delete("999111222")).thenReturn(Completable.complete());
    when(walletService.requestCardLink(eq("999111222"), any(LinkCardRequest.class)))
        .thenReturn(Single.just(wallet));
    when(paymentService.findByPhone("999111222")).thenReturn(Flowable.just(payment));
    when(paymentService.pay(any(YankiPaymentRequest.class))).thenReturn(Single.just(payment));
    when(paymentService.findById("y1")).thenReturn(Single.just(payment));

    String base = "/api/v1/yanki/wallets";
    web.get().uri(base).exchange().expectStatus().isOk();
    web.get().uri(base + "/999111222").exchange().expectStatus().isOk();
    web.post().uri(base).bodyValue(WalletRequest.builder().documentType(DocumentType.DNI)
            .documentNumber("12345678").phoneNumber("999111222").imei("123456789012345")
            .email("a@b.com").build())
        .exchange().expectStatus().isCreated();
    web.put().uri(base + "/999111222").bodyValue(new WalletUpdateRequest(null, "x@b.com"))
        .exchange().expectStatus().isOk();
    web.delete().uri(base + "/999111222").exchange().expectStatus().isNoContent();
    web.post().uri(base + "/999111222/debit-card").bodyValue(new LinkCardRequest("4213"))
        .exchange().expectStatus().isAccepted();
    web.get().uri(base + "/999111222/payments").exchange().expectStatus().isOk();
    web.post().uri("/api/v1/yanki/payments")
        .bodyValue(new YankiPaymentRequest("999111222", "988777666", BigDecimal.ONE))
        .exchange().expectStatus().isAccepted();
    web.get().uri("/api/v1/yanki/payments/y1").exchange().expectStatus().isOk();
  }

  @Test
  void validationAndErrors() {
    when(walletService.findByPhone("000"))
        .thenReturn(Single.error(new ResourceNotFoundException("no")));

    web.get().uri("/api/v1/yanki/wallets/000").exchange().expectStatus().isNotFound();
    web.post().uri("/api/v1/yanki/wallets").bodyValue(WalletRequest.builder()
            .documentType(DocumentType.DNI).documentNumber("1").phoneNumber("12")
            .imei("1").email("malo").build())
        .exchange().expectStatus().isBadRequest();
  }
}
