package com.lendledger.factory;

import com.lendledger.dto.transaction.CreateItemTransactionRequest;
import com.lendledger.dto.transaction.CreateMoneyTransactionRequest;
import com.lendledger.dto.transaction.TransactionRequest;
import com.lendledger.entity.Contact;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.entity.User;
import com.lendledger.enums.TransactionStatus;
import org.springframework.stereotype.Component;

import static com.lendledger.util.TextUtils.trimToNull;

/**
 * FACTORY PATTERN.
 * <p>
 * The service says "make me a transaction from this request" and the factory decides
 * WHICH class to create (MoneyTransaction or ItemTransaction) and WHICH status it starts with.
 * The service never writes {@code new MoneyTransaction(...)} itself, so the creation
 * rules live in one place.
 */
@Component
public class TransactionFactory {

    /**
     * @param owner    the logged-in user
     * @param contact  the contact (already checked to belong to the owner)
     * @param request  a CreateMoneyTransactionRequest or CreateItemTransactionRequest
     * @param photoUrl stored photo url for items (ignored for money), may be null
     */
    public Transaction create(User owner, Contact contact, TransactionRequest request, String photoUrl) {
        TransactionStatus initialStatus = initialStatusFor(contact);

        return switch (request.type()) {
            case MONEY -> {
                CreateMoneyTransactionRequest money = (CreateMoneyTransactionRequest) request;
                yield new MoneyTransaction(owner, contact, money.direction(), money.amount(),
                        money.transactionDate(), money.dueDate(), trimToNull(money.note()), initialStatus);
            }
            case ITEM -> {
                CreateItemTransactionRequest item = (CreateItemTransactionRequest) request;
                yield new ItemTransaction(owner, contact, item.direction(), item.itemName(),
                        trimToNull(item.description()), item.conditionGiven(), photoUrl,
                        item.transactionDate(), item.expectedReturnDate(), trimToNull(item.note()),
                        initialStatus);
            }
        };
    }

    /**
     * If the contact is a registered user, the record must first be confirmed by
     * that person (confirmation itself arrives in Update 2). Otherwise it is ACTIVE at once.
     */
    TransactionStatus initialStatusFor(Contact contact) {
        return contact.isLinked() ? TransactionStatus.PENDING_CONFIRMATION : TransactionStatus.ACTIVE;
    }
}
