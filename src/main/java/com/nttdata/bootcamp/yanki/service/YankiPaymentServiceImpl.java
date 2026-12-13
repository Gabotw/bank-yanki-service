package com.nttdata.bootcamp.yanki.service;

import com.nttdata.bootcamp.yanki.dto.YankiPaymentRequest;
import com.nttdata.bootcamp.yanki.dto.YankiPaymentResponse;
import com.nttdata.bootcamp.yanki.event.AccountMovementRequestEvent;
import com.nttdata.bootcamp.yanki.event.AccountMovementResultEvent;
import com.nttdata.bootcamp.yanki.event.YankiEventPublisher;
import com.nttdata.bootcamp.yanki.exception.BusinessRuleException;
import com.nttdata.bootcamp.yanki.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.yanki.mapper.YankiMapper;
import com.nttdata.bootcamp.yanki.model.Wallet;
import com.nttdata.bootcamp.yanki.model.YankiPayment;
import com.nttdata.bootcamp.yanki.model.YankiPaymentStatus;
import com.nttdata.bootcamp.yanki.repository.WalletRepository;
import com.nttdata.bootcamp.yanki.repository.YankiPaymentRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Pagos Yanki con patrón Saga coordinado por eventos.
 *
 * <ol>
 *   <li>Cargar al emisor: saldo del monedero o, si está vinculado, su cuenta (evento DEBIT).
 *   <li>Abonar al receptor: saldo del monedero o su cuenta vinculada (evento CREDIT).
 *   <li>Si el abono falla, se compensa devolviendo el dinero al emisor.
 * </ol>
 *
 * <p>El paso de la saga viaja en el requestId: "pagoId:DEBIT", "pagoId:CREDIT", "pagoId:REFUND".
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class YankiPaymentServiceImpl implements YankiPaymentService {

  static final String SOURCE = "YANKI";
  static final String STEP_DEBIT = "DEBIT";
  static final String STEP_CREDIT = "CREDIT";
  static final String STEP_REFUND = "REFUND";

  private final YankiPaymentRepository paymentRepository;
  private final WalletRepository walletRepository;
  private final YankiEventPublisher publisher;
  private final Clock clock;

  @Override
  public Single<YankiPaymentResponse> pay(YankiPaymentRequest request) {
    if (request.getFromPhone().equals(request.getToPhone())) {
      return Single.error(new BusinessRuleException("No puede enviarse un pago a sí mismo"));
    }
    return Single.zip(
            findWallet(request.getFromPhone()),
            findWallet(request.getToPhone()),
            (sender, receiver) -> sender)
        .flatMap(sender -> paymentRepository.save(newPayment(request)).flatMap(
            payment -> chargeSender(payment, sender)))
        .map(YankiMapper::toResponse);
  }

  @Override
  public Single<YankiPaymentResponse> findById(String id) {
    return paymentRepository
        .findById(id)
        .switchIfEmpty(Single.error(new ResourceNotFoundException("No existe el pago " + id)))
        .map(YankiMapper::toResponse);
  }

  @Override
  public Flowable<YankiPaymentResponse> findByPhone(String phone) {
    return paymentRepository
        .findByFromPhoneOrToPhoneOrderByCreatedAtDesc(phone, phone)
        .map(YankiMapper::toResponse);
  }

  @Override
  public Completable applyMovementResult(AccountMovementResultEvent event) {
    String[] parts = event.requestId().split(":");
    if (parts.length != 2) {
      return Completable.complete();
    }
    String paymentId = parts[0];
    String step = parts[1];
    if (STEP_REFUND.equals(step)) {
      log.info("Compensación del pago {}: {}", paymentId, event.status());
      return Completable.complete();
    }
    return paymentRepository
        .findById(paymentId)
        .flatMapCompletable(payment -> advance(payment, step, event));
  }

  /** Paso 1: carga al emisor. */
  private Single<YankiPayment> chargeSender(YankiPayment payment, Wallet sender) {
    if (sender.isLinked()) {
      return requestMovement(payment, STEP_DEBIT, sender.getLinkedAccountId())
          .andThen(Single.just(payment));
    }
    if (sender.getBalance().compareTo(payment.getAmount()) < 0) {
      return finish(payment, YankiPaymentStatus.REJECTED, "Saldo insuficiente en el monedero");
    }
    sender.setBalance(sender.getBalance().subtract(payment.getAmount()));
    return walletRepository.save(sender).flatMap(saved -> creditReceiver(payment));
  }

  /** Paso 2: abono al receptor. */
  private Single<YankiPayment> creditReceiver(YankiPayment payment) {
    return findWallet(payment.getToPhone())
        .flatMap(
            receiver -> {
              if (receiver.isLinked()) {
                return requestMovement(payment, STEP_CREDIT, receiver.getLinkedAccountId())
                    .andThen(Single.just(payment));
              }
              receiver.setBalance(receiver.getBalance().add(payment.getAmount()));
              return walletRepository
                  .save(receiver)
                  .flatMap(saved -> finish(payment, YankiPaymentStatus.COMPLETED, null));
            });
  }

  private Completable advance(YankiPayment payment, String step, AccountMovementResultEvent event) {
    boolean approved = "APPROVED".equals(event.status());
    if (STEP_DEBIT.equals(step)) {
      return approved
          ? creditReceiver(payment).ignoreElement()
          : finish(payment, YankiPaymentStatus.REJECTED, event.reason()).ignoreElement();
    }
    if (approved) {
      return finish(payment, YankiPaymentStatus.COMPLETED, null).ignoreElement();
    }
    return refundSender(payment)
        .andThen(Completable.defer(() -> finish(payment, YankiPaymentStatus.REJECTED,
            "No se pudo abonar al receptor: " + event.reason()).ignoreElement()));
  }

  /** Compensación: devuelve el dinero al emisor. */
  private Completable refundSender(YankiPayment payment) {
    return findWallet(payment.getFromPhone())
        .flatMapCompletable(
            sender -> {
              if (sender.isLinked()) {
                return requestMovement(payment, STEP_REFUND, sender.getLinkedAccountId());
              }
              sender.setBalance(sender.getBalance().add(payment.getAmount()));
              return walletRepository.save(sender).ignoreElement();
            });
  }

  private Completable requestMovement(YankiPayment payment, String step, String accountId) {
    String operation = STEP_DEBIT.equals(step) ? "DEBIT" : "CREDIT";
    return publisher.requestMovement(
        new AccountMovementRequestEvent(payment.getId() + ":" + step, SOURCE,
            List.of(accountId), operation, payment.getAmount()));
  }

  private Single<YankiPayment> finish(YankiPayment payment, YankiPaymentStatus status,
      String reason) {
    payment.setStatus(status);
    payment.setReason(reason);
    payment.setUpdatedAt(LocalDateTime.now(clock));
    return paymentRepository
        .save(payment)
        .doOnSuccess(p -> log.info("Pago Yanki {} {}", p.getId(), p.getStatus()));
  }

  private YankiPayment newPayment(YankiPaymentRequest request) {
    return YankiPayment.builder()
        .fromPhone(request.getFromPhone())
        .toPhone(request.getToPhone())
        .amount(request.getAmount())
        .status(YankiPaymentStatus.PENDING)
        .createdAt(LocalDateTime.now(clock))
        .build();
  }

  private Single<Wallet> findWallet(String phone) {
    return walletRepository
        .findByPhoneNumber(phone)
        .switchIfEmpty(Single.error(new ResourceNotFoundException("No existe monedero " + phone)));
  }
}
