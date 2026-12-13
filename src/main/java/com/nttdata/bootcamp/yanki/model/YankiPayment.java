package com.nttdata.bootcamp.yanki.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Pago entre monederos (colección yanki_payments). */
@Document("yanki_payments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YankiPayment {

  @Id private String id;
  private String fromPhone;
  private String toPhone;
  private BigDecimal amount;
  private YankiPaymentStatus status;
  private String reason;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}
