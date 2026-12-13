package com.nttdata.bootcamp.yanki.service;

import com.nttdata.bootcamp.yanki.dto.LinkCardRequest;
import com.nttdata.bootcamp.yanki.dto.WalletRequest;
import com.nttdata.bootcamp.yanki.dto.WalletResponse;
import com.nttdata.bootcamp.yanki.dto.WalletUpdateRequest;
import com.nttdata.bootcamp.yanki.event.CardLinkResultEvent;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

/** Gestión de monederos Yanki. */
public interface WalletService {

  /** Lista los monederos. */
  Flowable<WalletResponse> findAll();

  /** Obtiene un monedero por celular. */
  Single<WalletResponse> findByPhone(String phone);

  /** Crea un monedero. */
  Single<WalletResponse> create(WalletRequest request);

  /** Actualiza IMEI y/o correo. */
  Single<WalletResponse> update(String phone, WalletUpdateRequest request);

  /** Elimina un monedero sin saldo. */
  Completable delete(String phone);

  /** Solicita vincular el monedero a una tarjeta de débito (queda PENDING). */
  Single<WalletResponse> requestCardLink(String phone, LinkCardRequest request);

  /** Aplica la respuesta de debit-card-service a la vinculación. */
  Completable applyLinkResult(CardLinkResultEvent event);
}
