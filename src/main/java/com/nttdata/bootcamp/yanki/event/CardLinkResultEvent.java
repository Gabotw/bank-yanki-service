package com.nttdata.bootcamp.yanki.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Respuesta de debit-card-service a la vinculación.
 *
 * @param requestId id de correlación
 * @param phoneNumber celular del monedero
 * @param cardNumber número de la tarjeta
 * @param status LINKED o REJECTED
 * @param mainAccountId cuenta principal de la tarjeta
 * @param reason motivo del rechazo
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CardLinkResultEvent(
    String requestId,
    String phoneNumber,
    String cardNumber,
    String status,
    String mainAccountId,
    String reason) {}
