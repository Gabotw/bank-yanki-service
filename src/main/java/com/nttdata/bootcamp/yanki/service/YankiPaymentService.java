package com.nttdata.bootcamp.yanki.service;

import com.nttdata.bootcamp.yanki.dto.YankiPaymentRequest;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentResponse;
import com.nttdata.bootcamp.yanki.event.AccountMovementResultEvent;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

/** Pagos entre monederos Yanki. */
public interface YankiPaymentService {

  /** Envía un pago usando solo los celulares. */
  Single<YankiPaymentResponse> pay(YankiPaymentRequest request);

  /** Consulta un pago. */
  Single<YankiPaymentResponse> findById(String id);

  /** Pagos enviados o recibidos por un celular. */
  Flowable<YankiPaymentResponse> findByPhone(String phone);

  /** Avanza la saga del pago con la respuesta de account-service. */
  Completable applyMovementResult(AccountMovementResultEvent event);
}
