package com.nttdata.bootcamp.yanki.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.yanki.dto.YankiPaymentRequest;
import com.nttdata.bootcamp.yanki.event.AccountMovementRequestEvent;
import com.nttdata.bootcamp.yanki.event.AccountMovementResultEvent;
import com.nttdata.bootcamp.yanki.event.YankiEventPublisher;
import com.nttdata.bootcamp.yanki.exception.BusinessRuleException;
import com.nttdata.bootcamp.yanki.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.yanki.model.LinkStatus;
import com.nttdata.bootcamp.yanki.model.Wallet;
import com.nttdata.bootcamp.yanki.model.YankiPayment;
import com.nttdata.bootcamp.yanki.model.YankiPaymentStatus;
import com.nttdata.bootcamp.yanki.repository.WalletRepository;
import com.nttdata.bootcamp.yanki.repository.YankiPaymentRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class YankiPaymentServiceImplTest {

  @Mock private YankiPaymentRepository paymentRepository;
  @Mock private WalletRepository walletRepository;
  @Mock private YankiEventPublisher publisher;

  private YankiPaymentServiceImpl service;
  private Wallet sender;
  private Wallet receiver;
  private YankiPayment saved;

  @BeforeEach
  void setUp() {
    service = new YankiPaymentServiceImpl(paymentRepository, walletRepository, publisher,
        Clock.systemUTC());
    sender = wallet("911111111", new BigDecimal("50"));
    receiver = wallet("922222222", BigDecimal.ZERO);
    lenient().when(walletRepository.findByPhoneNumber("911111111")).thenReturn(Maybe.just(sender));
    lenient().when(walletRepository.findByPhoneNumber("922222222"))
        .thenReturn(Maybe.just(receiver));
    lenient().when(walletRepository.findByPhoneNumber("000")).thenReturn(Maybe.empty());
    lenient().when(walletRepository.save(any(Wallet.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Wallet.class)));
    lenient().when(paymentRepository.save(any(YankiPayment.class))).thenAnswer(inv -> {
      YankiPayment p = inv.getArgument(0, YankiPayment.class);
      if (p.getId() == null) {
        p.setId("y1");
      }
      saved = p;
      return Single.just(p);
    });
    lenient().when(publisher.requestMovement(any())).thenReturn(Completable.complete());
  }

  private static Wallet wallet(String phone, BigDecimal balance) {
    return Wallet.builder().id(phone).phoneNumber(phone).balance(balance)
        .linkStatus(LinkStatus.NONE).build();
  }

  private static void link(Wallet wallet, String accountId) {
    wallet.setLinkStatus(LinkStatus.LINKED);
    wallet.setLinkedAccountId(accountId);
  }

  private YankiPaymentRequest request(String amount) {
    return new YankiPaymentRequest("911111111", "922222222", new BigDecimal(amount));
  }

  @Test
  void walletToWalletCompletesImmediately() {
    service.pay(request("20")).test()
        .assertValue(p -> p.status() == YankiPaymentStatus.COMPLETED);
    assertThat(sender.getBalance()).isEqualByComparingTo("30");
    assertThat(receiver.getBalance()).isEqualByComparingTo("20");
    verify(publisher, never()).requestMovement(any());
  }

  @Test
  void rejectsInsufficientBalanceSelfPaymentAndUnknownPhone() {
    service.pay(request("80")).test()
        .assertValue(p -> p.status() == YankiPaymentStatus.REJECTED);
    service.pay(new YankiPaymentRequest("911111111", "911111111", BigDecimal.ONE)).test()
        .assertError(BusinessRuleException.class);
    service.pay(new YankiPaymentRequest("911111111", "000", BigDecimal.ONE)).test()
        .assertError(ResourceNotFoundException.class);
  }

  @Test
  void linkedSenderStaysPendingUntilAccountServiceAnswers() {
    link(sender, "a1");

    service.pay(request("20")).test()
        .assertValue(p -> p.status() == YankiPaymentStatus.PENDING);
    ArgumentCaptor<AccountMovementRequestEvent> captor =
        ArgumentCaptor.forClass(AccountMovementRequestEvent.class);
    verify(publisher).requestMovement(captor.capture());
    assertThat(captor.getValue().requestId()).isEqualTo("y1:DEBIT");
    assertThat(captor.getValue().operation()).isEqualTo("DEBIT");

    when(paymentRepository.findById("y1")).thenReturn(Maybe.just(saved));
    service.applyMovementResult(new AccountMovementResultEvent("y1:DEBIT", "YANKI", "APPROVED",
        "a1", null)).test().assertComplete();
    assertThat(saved.getStatus()).isEqualTo(YankiPaymentStatus.COMPLETED);
    assertThat(receiver.getBalance()).isEqualByComparingTo("20");
  }

  @Test
  void debitRejectedRejectsPayment() {
    link(sender, "a1");
    service.pay(request("20")).test().assertComplete();
    when(paymentRepository.findById("y1")).thenReturn(Maybe.just(saved));

    service.applyMovementResult(new AccountMovementResultEvent("y1:DEBIT", "YANKI", "REJECTED",
        null, "Saldo insuficiente")).test().assertComplete();
    assertThat(saved.getStatus()).isEqualTo(YankiPaymentStatus.REJECTED);
  }

  @Test
  void creditRejectedCompensatesSender() {
    link(receiver, "b1");
    service.pay(request("20")).test()
        .assertValue(p -> p.status() == YankiPaymentStatus.PENDING);
    assertThat(sender.getBalance()).isEqualByComparingTo("30");
    when(paymentRepository.findById("y1")).thenReturn(Maybe.just(saved));

    service.applyMovementResult(new AccountMovementResultEvent("y1:CREDIT", "YANKI", "REJECTED",
        null, "Cuenta inexistente")).test().assertComplete();
    assertThat(sender.getBalance()).isEqualByComparingTo("50");
    assertThat(saved.getStatus()).isEqualTo(YankiPaymentStatus.REJECTED);
  }

  @Test
  void creditApprovedAndIgnoredMessages() {
    link(receiver, "b1");
    service.pay(request("20")).test().assertComplete();
    when(paymentRepository.findById("y1")).thenReturn(Maybe.just(saved));

    service.applyMovementResult(new AccountMovementResultEvent("y1:CREDIT", "YANKI", "APPROVED",
        "b1", null)).test().assertComplete();
    assertThat(saved.getStatus()).isEqualTo(YankiPaymentStatus.COMPLETED);

    service.applyMovementResult(new AccountMovementResultEvent("y1:REFUND", "YANKI", "APPROVED",
        "a1", null)).test().assertComplete();
    service.applyMovementResult(new AccountMovementResultEvent("sin-paso", "YANKI", "APPROVED",
        "a1", null)).test().assertComplete();
  }

  @Test
  void queries() {
    YankiPayment p = YankiPayment.builder().id("y9").status(YankiPaymentStatus.COMPLETED).build();
    when(paymentRepository.findById("y9")).thenReturn(Maybe.just(p));
    when(paymentRepository.findById("no")).thenReturn(Maybe.empty());
    when(paymentRepository.findByFromPhoneOrToPhoneOrderByCreatedAtDesc("911111111", "911111111"))
        .thenReturn(Flowable.just(p));

    service.findById("y9").test().assertComplete();
    service.findById("no").test().assertError(ResourceNotFoundException.class);
    service.findByPhone("911111111").test().assertValueCount(1);
  }
}
