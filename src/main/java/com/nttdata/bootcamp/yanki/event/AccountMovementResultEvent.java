package com.nttdata.bootcamp.yanki.event;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resultado de una solicitud de movimiento (publicado por account-service).
 *
 * @param requestId id de correlación
 * @param source origen de la solicitud
 * @param status APPROVED o REJECTED
 * @param accountId cuenta debitada
 * @param reason motivo del rechazo
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountMovementResultEvent(
    String requestId, String source, String status, String accountId, String reason) {

  /** Indica si el movimiento fue aprobado. */
  @JsonIgnore
  public boolean isApproved() {
    return "APPROVED".equals(status);
  }
}
