package com.nttdata.bootcamp.yanki.dto;

import com.nttdata.bootcamp.yanki.model.DocumentType;
import com.nttdata.bootcamp.yanki.model.LinkStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Monedero devuelto por la API.
 *
 * @param id id
 * @param documentType tipo de documento
 * @param documentNumber número de documento
 * @param phoneNumber celular
 * @param email correo
 * @param balance saldo propio (si no está vinculado)
 * @param linkStatus NONE, PENDING o LINKED
 * @param linkedCardNumber tarjeta vinculada
 * @param createdAt fecha de creación
 */
public record WalletResponse(
    String id,
    DocumentType documentType,
    String documentNumber,
    String phoneNumber,
    String email,
    BigDecimal balance,
    LinkStatus linkStatus,
    String linkedCardNumber,
    LocalDateTime createdAt) {}
