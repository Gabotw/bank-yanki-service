package com.nttdata.bootcamp.yanki.service;

import com.nttdata.bootcamp.yanki.dto.LinkCardRequest;
import com.nttdata.bootcamp.yanki.dto.WalletRequest;
import com.nttdata.bootcamp.yanki.dto.WalletResponse;
import com.nttdata.bootcamp.yanki.dto.WalletUpdateRequest;
import com.nttdata.bootcamp.yanki.event.CardLinkRequestEvent;
import com.nttdata.bootcamp.yanki.event.CardLinkResultEvent;
import com.nttdata.bootcamp.yanki.event.YankiEventPublisher;
import com.nttdata.bootcamp.yanki.exception.BusinessRuleException;
import com.nttdata.bootcamp.yanki.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.yanki.mapper.YankiMapper;
import com.nttdata.bootcamp.yanki.model.LinkStatus;
import com.nttdata.bootcamp.yanki.model.Wallet;
import com.nttdata.bootcamp.yanki.repository.WalletRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Implementación reactiva (RxJava 3) de monederos. */
@Slf4j
@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

  private static final String LINKED = "LINKED";

  private final WalletRepository repository;
  private final YankiEventPublisher publisher;
  private final Clock clock;

  @Override
  public Flowable<WalletResponse> findAll() {
    return repository.findAll().map(YankiMapper::toResponse);
  }

  @Override
  public Single<WalletResponse> findByPhone(String phone) {
    return findWallet(phone).map(YankiMapper::toResponse);
  }

  @Override
  public Single<WalletResponse> create(WalletRequest request) {
    return repository
        .existsByPhoneNumber(request.getPhoneNumber())
        .flatMap(
            exists ->
                exists
                    ? Single.<Wallet>error(
                        new BusinessRuleException("El celular ya tiene un monedero Yanki"))
                    : repository.save(
                        Wallet.builder()
                            .documentType(request.getDocumentType())
                            .documentNumber(request.getDocumentNumber())
                            .phoneNumber(request.getPhoneNumber())
                            .imei(request.getImei())
                            .email(request.getEmail())
                            .balance(BigDecimal.ZERO)
                            .linkStatus(LinkStatus.NONE)
                            .createdAt(LocalDateTime.now(clock))
                            .build()))
        .doOnSuccess(w -> log.info("Monedero creado para {}", w.getPhoneNumber()))
        .map(YankiMapper::toResponse);
  }

  @Override
  public Single<WalletResponse> update(String phone, WalletUpdateRequest request) {
    return findWallet(phone)
        .map(
            wallet -> {
              Optional.ofNullable(request.getImei()).ifPresent(wallet::setImei);
              Optional.ofNullable(request.getEmail()).ifPresent(wallet::setEmail);
              return wallet;
            })
        .flatMap(repository::save)
        .map(YankiMapper::toResponse);
  }

  @Override
  public Completable delete(String phone) {
    return findWallet(phone)
        .flatMapCompletable(
            wallet ->
                wallet.getBalance().signum() == 0
                    ? repository.delete(wallet)
                    : Completable.error(
                        new BusinessRuleException("No se puede eliminar un monedero con saldo")));
  }

  @Override
  public Single<WalletResponse> requestCardLink(String phone, LinkCardRequest request) {
    return findWallet(phone)
        .map(
            wallet -> {
              wallet.setLinkStatus(LinkStatus.PENDING);
              wallet.setLinkedCardNumber(request.getCardNumber());
              return wallet;
            })
        .flatMap(repository::save)
        .flatMap(
            wallet ->
                publisher
                    .requestCardLink(
                        new CardLinkRequestEvent(wallet.getId() + ":" + wallet.getPhoneNumber(),
                            wallet.getPhoneNumber(), request.getCardNumber()))
                    .andThen(Single.just(wallet)))
        .doOnSuccess(w -> log.info("Vinculación de {} con tarjeta solicitada", phone))
        .map(YankiMapper::toResponse);
  }

  @Override
  public Completable applyLinkResult(CardLinkResultEvent event) {
    return repository
        .findByPhoneNumber(event.phoneNumber())
        .map(
            wallet -> {
              boolean linked = LINKED.equals(event.status());
              wallet.setLinkStatus(linked ? LinkStatus.LINKED : LinkStatus.NONE);
              wallet.setLinkedAccountId(linked ? event.mainAccountId() : null);
              wallet.setLinkedCardNumber(linked ? event.cardNumber() : null);
              return wallet;
            })
        .flatMapSingle(repository::save)
        .doOnSuccess(w -> log.info("Monedero {} vinculación: {}", w.getPhoneNumber(),
            w.getLinkStatus()))
        .ignoreElement();
  }

  private Single<Wallet> findWallet(String phone) {
    return repository
        .findByPhoneNumber(phone)
        .switchIfEmpty(Single.error(new ResourceNotFoundException("No existe monedero " + phone)));
  }
}
