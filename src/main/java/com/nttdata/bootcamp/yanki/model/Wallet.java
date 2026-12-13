package com.nttdata.bootcamp.yanki.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Monedero Yanki (colección wallets).
 *
 * <p>Si está vinculado a una tarjeta de débito (LINKED), los pagos se cargan o abonan en la
 * cuenta principal de esa tarjeta; si no, se usa el saldo propio del monedero.
 */
@Document("wallets")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wallet {

  @Id private String id;
  private DocumentType documentType;
  private String documentNumber;

  @Indexed(unique = true)
  private String phoneNumber;

  private String imei;
  private String email;
  private BigDecimal balance;
  private LinkStatus linkStatus;
  private String linkedCardNumber;
  private String linkedAccountId;
  private LocalDateTime createdAt;

  /** Indica si los movimientos van a la cuenta bancaria vinculada. */
  public boolean isLinked() {
    return linkStatus == LinkStatus.LINKED;
  }
}
