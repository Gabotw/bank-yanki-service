package com.nttdata.bootcamp.yanki.dto;

import com.nttdata.bootcamp.yanki.model.YankiPaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pago Yanki devuelto por la API.
 *
 * @param id id del pago
 * @param fromPhone celular que envía
 * @param toPhone celular que recibe
 * @param amount monto
 * @param status PENDING, COMPLETED o REJECTED
 * @param reason motivo del rechazo
 * @param createdAt fecha
 */
public record YankiPaymentResponse(
    String id,
    String fromPhone,
    String toPhone,
    BigDecimal amount,
    YankiPaymentStatus status,
    String reason,
    LocalDateTime createdAt) {}
