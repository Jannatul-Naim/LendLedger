package com.lendledger.mapper;

import com.lendledger.dto.transaction.RepaymentResponse;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.dto.transaction.TransactionResponse.ItemDetails;
import com.lendledger.dto.transaction.TransactionResponse.MoneyDetails;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Repayment;
import com.lendledger.entity.Transaction;
import com.lendledger.enums.ViewerRole;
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

    /** For the owner's own lists and forms. */
    public TransactionResponse toResponse(Transaction tx) {
        return toResponse(tx, ViewerRole.OWNER);
    }

    /** For a record that may be seen by its owner OR by the counterparty. */
    public TransactionResponse toResponse(Transaction tx, Long viewerId) {
        return toResponse(tx, tx.isOwnedBy(viewerId) ? ViewerRole.OWNER : ViewerRole.COUNTERPARTY);
    }

    public RepaymentResponse toRepaymentResponse(Repayment repayment) {
        return new RepaymentResponse(repayment.getId(), repayment.getAmount(), repayment.getPaidDate(),
                repayment.getNote(), repayment.getCreatedAt());
    }

    private TransactionResponse toResponse(Transaction tx, ViewerRole viewerRole) {
        return new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getDirection(),
                tx.getStatus(),
                tx.getDisplayValue(),          // polymorphic
                tx.isSettled(),                // polymorphic
                tx.isEditable(),
                tx.isPastDue(LocalDate.now()),
                viewerRole,
                tx.getOwner().getId(),
                tx.getOwner().getFullName(),
                tx.getContact().getId(),
                tx.getContact().getName(),
                tx.hasCounterparty(),
                tx.hasCounterparty() ? tx.getCounterparty().getId() : null,
                tx.getLastReminderDate(),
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
