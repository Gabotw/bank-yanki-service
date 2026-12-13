package com.nttdata.bootcamp.yanki.repository;

import com.nttdata.bootcamp.yanki.model.YankiPayment;
import io.reactivex.rxjava3.core.Flowable;
import org.springframework.data.repository.reactive.RxJava3CrudRepository;
import org.springframework.stereotype.Repository;

/** Repositorio reactivo de pagos Yanki. */
@Repository
public interface YankiPaymentRepository extends RxJava3CrudRepository<YankiPayment, String> {

  /** Pagos enviados o recibidos por un celular, del más reciente al más antiguo. */
  Flowable<YankiPayment> findByFromPhoneOrToPhoneOrderByCreatedAtDesc(String from, String to);
}
