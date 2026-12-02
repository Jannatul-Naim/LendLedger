package com.lendledger.mapper;

import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.dto.transaction.TransactionResponse.ItemDetails;
import com.lendledger.dto.transaction.TransactionResponse.MoneyDetails;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Converts any Transaction (money OR item) into a TransactionResponse.
 * <p>
 * POLYMORPHISM: {@code getDisplayValue()}, {@code isSettled()} and {@code getType()} are
 * called on the abstract Transaction type - Java runs the MoneyTransaction or
 * ItemTransaction version automatically. Only the extra type-specific fields need
 * a type check.
 */
@Component
public class TransactionMapper {

    public TransactionResponse toResponse(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getDirection(),
                tx.getStatus(),
                tx.getDisplayValue(),          // polymorphic
                tx.isSettled(),                // polymorphic
                tx.isEditable(),
                tx.isPastDue(LocalDate.now()),
                tx.getContact().getId(),
                tx.getContact().getName(),
                tx.getTransactionDate(),
                tx.getDueDate(),
                tx.getNote(),
                tx.getCreatedAt(),
                tx.getUpdatedAt(),
                moneyDetails(tx),
                itemDetails(tx)
        );
    }

    private MoneyDetails moneyDetails(Transaction tx) {
        if (tx instanceof MoneyTransaction money) {
            return new MoneyDetails(money.getAmount(), money.getPaidAmount(), money.getRemainingAmount());
        }
        return null;
    }

    private ItemDetails itemDetails(Transaction tx) {
        if (tx instanceof ItemTransaction item) {
            return new ItemDetails(
                    item.getItemName(),
                    item.getDescription(),
                    item.getPhotoUrl(),
                    item.getConditionGiven(),
                    item.getConditionReturned(),
                    item.getExpectedReturnDate(),
                    item.getReturnedDate()
            );
        }
        return null;
    }
}
