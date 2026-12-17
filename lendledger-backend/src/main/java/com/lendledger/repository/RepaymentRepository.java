package com.lendledger.repository;

import com.lendledger.entity.Repayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repayment history. (New repayments are saved through MoneyTransaction's cascade,
 * this repository is only used to read the history.)
 */
public interface RepaymentRepository extends JpaRepository<Repayment, Long> {

    List<Repayment> findByTransactionIdOrderByPaidDateAscIdAsc(Long transactionId);
}
