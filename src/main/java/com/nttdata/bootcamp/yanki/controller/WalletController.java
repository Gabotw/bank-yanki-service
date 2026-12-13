package com.nttdata.bootcamp.yanki.controller;

import com.nttdata.bootcamp.yanki.dto.LinkCardRequest;
import com.nttdata.bootcamp.yanki.dto.WalletRequest;
import com.nttdata.bootcamp.yanki.dto.WalletResponse;
import com.nttdata.bootcamp.yanki.dto.WalletUpdateRequest;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentResponse;
import com.nttdata.bootcamp.yanki.service.WalletService;
import com.nttdata.bootcamp.yanki.service.YankiPaymentService;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints REST reactivos (RxJava) de monederos Yanki. */
@RestController
@RequestMapping("/api/v1/yanki/wallets")
@RequiredArgsConstructor
public class WalletController {

  private final WalletService walletService;
  private final YankiPaymentService paymentService;

  /** Lista los monederos. */
  @GetMapping
  public Flowable<WalletResponse> findAll() {
    return walletService.findAll();
  }

  /** Obtiene un monedero por celular. */
  @GetMapping("/{phone}")
  public Single<WalletResponse> findByPhone(@PathVariable String phone) {
    return walletService.findByPhone(phone);
  }

  /** Crea un monedero. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Single<WalletResponse> create(@Valid @RequestBody WalletRequest request) {
    return walletService.create(request);
  }

  /** Actualiza IMEI y/o correo. */
  @PutMapping("/{phone}")
  public Single<WalletResponse> update(
      @PathVariable String phone, @Valid @RequestBody WalletUpdateRequest request) {
    return walletService.update(phone, request);
  }

  /** Elimina un monedero sin saldo. */
  @DeleteMapping("/{phone}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Completable delete(@PathVariable String phone) {
    return walletService.delete(phone);
  }

  /** Solicita vincular el monedero a una tarjeta de débito (202: se confirma por Kafka). */
  @PostMapping("/{phone}/debit-card")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public Single<WalletResponse> linkCard(
      @PathVariable String phone, @Valid @RequestBody LinkCardRequest request) {
    return walletService.requestCardLink(phone, request);
  }

  /** Pagos enviados o recibidos por el celular. */
  @GetMapping("/{phone}/payments")
  public Flowable<YankiPaymentResponse> payments(@PathVariable String phone) {
    return paymentService.findByPhone(phone);
  }
}
