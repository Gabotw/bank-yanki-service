package com.nttdata.bootcamp.yanki.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Pago entre monederos usando solo los números de celular. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YankiPaymentRequest {

  @NotBlank private String fromPhone;
  @NotBlank private String toPhone;

  @NotNull
  @DecimalMin("0.01")
  private BigDecimal amount;
}
