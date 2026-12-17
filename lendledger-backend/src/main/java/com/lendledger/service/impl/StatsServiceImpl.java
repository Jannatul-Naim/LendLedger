package com.lendledger.service.impl;

import com.lendledger.dto.fastapi.DashboardRequest;
import com.lendledger.dto.fastapi.DashboardRequest.RecordRow;
import com.lendledger.dto.stats.DashboardResponse;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.StatsService;
import com.lendledger.service.fastapi.FastApiClient;
import com.lendledger.util.Perspective;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static com.lendledger.repository.TransactionSpecifications.ownedBy;
import static com.lendledger.repository.TransactionSpecifications.sharedWith;

/**
 * Collects the user's records (his own + those shared with him), turns each one into a
 * plain row seen from HIS side, and asks the Python service for the statistics.
 * <p>
 * POLYMORPHISM: the list mixes MoneyTransaction and ItemTransaction objects;
 * {@code getDisplayValue()} gives the right text for each without any if/else.
 */
@Service
public class StatsServiceImpl implements StatsService {

    private final TransactionRepository transactionRepository;
    private final FastApiClient fastApiClient;
    private final Clock clock;
    private final int dueSoonDays;

    public StatsServiceImpl(TransactionRepository transactionRepository, FastApiClient fastApiClient, Clock clock,
                            @Value("${app.stats.due-soon-days:7}") int dueSoonDays) {
        this.transactionRepository = transactionRepository;
        this.fastApiClient = fastApiClient;
        this.clock = clock;
        this.dueSoonDays = dueSoonDays;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse dashboard(Long userId, int months) {
        if (months < 1 || months > 24) {
            throw new BusinessRuleException("months must be between 1 and 24");
        }
        List<Transaction> records = transactionRepository.findAll(ownedBy(userId).or(sharedWith(userId)),
                Sort.by("transactionDate", "id"));
        List<RecordRow> rows = records.stream().map(tx -> toRow(tx, userId)).toList();
        return fastApiClient.dashboard(new DashboardRequest(LocalDate.now(clock), months, dueSoonDays, rows));
    }

    /** One record, from the viewer's side. */
    static RecordRow toRow(Transaction tx, Long viewerId) {
        Perspective view = Perspective.of(tx, viewerId);
        MoneyTransaction money = (tx instanceof MoneyTransaction m) ? m : null;
        return new RecordRow(
                tx.getId(),
                tx.getType().name(),
                view.direction().name(),
                tx.getStatus().name(),
                view.personName(),
                tx.getTransactionDate(),
                tx.getDueDate(),
                money == null ? null : money.getAmount(),
                money == null ? null : money.getRemainingAmount(),
                tx.getDisplayValue(),
                view.shared());
    }
}
