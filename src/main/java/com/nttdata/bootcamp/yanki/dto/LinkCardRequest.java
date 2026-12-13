package com.nttdata.bootcamp.yanki.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Tarjeta de débito a vincular. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LinkCardRequest {

  @NotBlank private String cardNumber;
}
