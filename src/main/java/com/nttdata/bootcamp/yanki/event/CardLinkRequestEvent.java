package com.nttdata.bootcamp.yanki.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Solicitud para vincular un monedero a una tarjeta de débito.
 *
 * @param requestId id de correlación
 * @param phoneNumber celular del monedero
 * @param cardNumber número de la tarjeta de débito
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CardLinkRequestEvent(String requestId, String phoneNumber, String cardNumber) {}
