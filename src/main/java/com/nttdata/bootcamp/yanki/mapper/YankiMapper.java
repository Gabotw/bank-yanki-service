package com.nttdata.bootcamp.yanki.mapper;

import com.nttdata.bootcamp.yanki.dto.WalletResponse;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentResponse;
import com.nttdata.bootcamp.yanki.model.Wallet;
import com.nttdata.bootcamp.yanki.model.YankiPayment;

/** Convierte entidades en respuestas de la API. */
public final class YankiMapper {

  private YankiMapper() {}

  /** Convierte un monedero en su respuesta (sin IMEI). */
  public static WalletResponse toResponse(Wallet w) {
    return new WalletResponse(w.getId(), w.getDocumentType(), w.getDocumentNumber(),
        w.getPhoneNumber(), w.getEmail(), w.getBalance(), w.getLinkStatus(),
        w.getLinkedCardNumber(), w.getCreatedAt());
  }

  /** Convierte un pago en su respuesta. */
  public static YankiPaymentResponse toResponse(YankiPayment p) {
    return new YankiPaymentResponse(p.getId(), p.getFromPhone(), p.getToPhone(), p.getAmount(),
        p.getStatus(), p.getReason(), p.getCreatedAt());
  }
}
