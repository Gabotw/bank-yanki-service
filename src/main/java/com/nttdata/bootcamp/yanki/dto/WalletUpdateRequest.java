package com.nttdata.bootcamp.yanki.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Datos modificables del monedero (cambio de celular físico o de correo). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WalletUpdateRequest {

  @Pattern(regexp = "\\d{15}", message = "el IMEI tiene 15 dígitos")
  private String imei;

  @Email private String email;
}
