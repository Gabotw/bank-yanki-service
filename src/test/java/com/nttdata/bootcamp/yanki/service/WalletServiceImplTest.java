package com.nttdata.bootcamp.yanki.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nttdata.bootcamp.yanki.dto.LinkCardRequest;
import com.nttdata.bootcamp.yanki.dto.WalletRequest;
import com.nttdata.bootcamp.yanki.dto.WalletUpdateRequest;
import com.nttdata.bootcamp.yanki.event.CardLinkResultEvent;
import com.nttdata.bootcamp.yanki.event.YankiEventPublisher;
import com.nttdata.bootcamp.yanki.exception.BusinessRuleException;
import com.nttdata.bootcamp.yanki.exception.ResourceNotFoundException;
import com.nttdata.bootcamp.yanki.model.DocumentType;
import com.nttdata.bootcamp.yanki.model.LinkStatus;
import com.nttdata.bootcamp.yanki.model.Wallet;
import com.nttdata.bootcamp.yanki.repository.WalletRepository;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

  @Mock private WalletRepository repository;
  @Mock private YankiEventPublisher publisher;

  private WalletServiceImpl service;
  private Wallet wallet;

  @BeforeEach
  void setUp() {
    service = new WalletServiceImpl(repository, publisher, Clock.systemUTC());
    wallet = Wallet.builder().id("w1").phoneNumber("999111222").balance(BigDecimal.ZERO)
        .linkStatus(LinkStatus.NONE).build();
    lenient().when(repository.findByPhoneNumber("999111222")).thenReturn(Maybe.just(wallet));
    lenient().when(repository.findByPhoneNumber("000")).thenReturn(Maybe.empty());
    lenient().when(repository.save(any(Wallet.class)))
        .thenAnswer(inv -> Single.just(inv.getArgument(0, Wallet.class)));
  }

  private WalletRequest request() {
    return WalletRequest.builder().documentType(DocumentType.DNI).documentNumber("12345678")
        .phoneNumber("999111222").imei("123456789012345").email("a@b.com").build();
  }

  @Test
  void createsWalletWithZeroBalanceOrRejectsDuplicatedPhone() {
    when(repository.existsByPhoneNumber("999111222")).thenReturn(Single.just(false), Single.just(true));

    service.create(request()).test()
        .assertValue(w -> w.balance().signum() == 0 && w.linkStatus() == LinkStatus.NONE);
    service.create(request()).test().assertError(BusinessRuleException.class);
  }

  @Test
  void queriesAndUpdate() {
    when(repository.findAll()).thenReturn(Flowable.just(wallet));

    service.findAll().test().assertValueCount(1);
    service.findByPhone("000").test().assertError(ResourceNotFoundException.class);
    service.update("999111222", new WalletUpdateRequest(null, "nuevo@b.com")).test()
        .assertValue(w -> "nuevo@b.com".equals(w.email()));
  }

  @Test
  void deleteOnlyWithoutBalance() {
    when(repository.delete(wallet)).thenReturn(Completable.complete());
    service.delete("999111222").test().assertComplete();

    wallet.setBalance(BigDecimal.ONE);
    service.delete("999111222").test().assertError(BusinessRuleException.class);
  }

  @Test
  void linkRequestLeavesWalletPendingAndPublishesEvent() {
    when(publisher.requestCardLink(any())).thenReturn(Completable.complete());

    service.requestCardLink("999111222", new LinkCardRequest("4213")).test()
        .assertValue(w -> w.linkStatus() == LinkStatus.PENDING);
    verify(publisher).requestCardLink(any());
  }

  @Test
  void appliesLinkResult() {
    service.applyLinkResult(new CardLinkResultEvent("r", "999111222", "4213", "LINKED", "a1", null))
        .test().assertComplete();
    assertThat(wallet.isLinked()).isTrue();
    assertThat(wallet.getLinkedAccountId()).isEqualTo("a1");

    service.applyLinkResult(new CardLinkResultEvent("r", "999111222", "0000", "REJECTED", null,
        "no existe")).test().assertComplete();
    assertThat(wallet.getLinkStatus()).isEqualTo(LinkStatus.NONE);
  }
}
