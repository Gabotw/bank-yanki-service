package com.nttdata.bootcamp.yanki.controller;

import com.nttdata.bootcamp.yanki.dto.YankiPaymentRequest;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentResponse;
import com.nttdata.bootcamp.yanki.service.YankiPaymentService;
import io.reactivex.rxjava3.core.Single;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Pagos entre monederos Yanki. */
@RestController
@RequestMapping("/api/v1/yanki/payments")
@RequiredArgsConstructor
public class YankiPaymentController {

  private final YankiPaymentService paymentService;

  /** Envía un pago (202: puede completarse después si hay cuentas vinculadas). */
  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  public Single<YankiPaymentResponse> pay(@Valid @RequestBody YankiPaymentRequest request) {
    return paymentService.pay(request);
  }

  /** Consulta un pago. */
  @GetMapping("/{id}")
  public Single<YankiPaymentResponse> findById(@PathVariable String id) {
    return paymentService.findById(id);
  }
}
