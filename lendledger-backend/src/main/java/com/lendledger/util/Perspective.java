package com.lendledger.util;

import com.lendledger.entity.Transaction;
import com.lendledger.enums.TransactionDirection;

/**
 * A record "as seen by" one user.
 * <p>
 * Records are stored from the OWNER's side. When Karim looks at a record that Rahim made
 * ("Rahim LENT 500 to Karim"), Karim must see "I BORROWED 500 from Rahim".
 * The frontend has the same helper ({@code utils/perspective.js}); the dashboard statistics
 * and the Excel report use this one.
 *
 * @param shared     true if somebody else recorded it (I am the counterparty)
 * @param direction  LEND or BORROW from MY side
 * @param personName the other person (contact name for my records, owner's name for shared ones)
 */
public record Perspective(boolean shared, TransactionDirection direction, String personName) {

    public static Perspective of(Transaction tx, Long viewerId) {
        if (tx.isOwnedBy(viewerId)) {
            return new Perspective(false, tx.getDirection(), tx.getContact().getName());
        }
        return new Perspective(true, tx.getDirection().opposite(), tx.getOwner().getFullName());
    }
}
