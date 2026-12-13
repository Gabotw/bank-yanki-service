package com.nttdata.bootcamp.yanki.repository;

import com.nttdata.bootcamp.yanki.model.Wallet;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import org.springframework.data.repository.reactive.RxJava3CrudRepository;
import org.springframework.stereotype.Repository;

/** Repositorio reactivo (RxJava 3) de monederos. */
@Repository
public interface WalletRepository extends RxJava3CrudRepository<Wallet, String> {

  /** Busca un monedero por número de celular. */
  Maybe<Wallet> findByPhoneNumber(String phoneNumber);

  /** Indica si el celular ya tiene monedero. */
  Single<Boolean> existsByPhoneNumber(String phoneNumber);
}
