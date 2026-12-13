package com.nttdata.bootcamp.yanki.dto;

import com.nttdata.bootcamp.yanki.model.DocumentType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Datos para crear un monedero (no se requiere ser cliente del banco). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletRequest {

  @NotNull private DocumentType documentType;
  @NotBlank private String documentNumber;

  @NotBlank
  @Pattern(regexp = "9\\d{8}", message = "debe ser un celular de 9 dígitos que empiece con 9")
  private String phoneNumber;

  @NotBlank
  @Pattern(regexp = "\\d{15}", message = "el IMEI tiene 15 dígitos")
  private String imei;

  @NotBlank @Email private String email;
}
