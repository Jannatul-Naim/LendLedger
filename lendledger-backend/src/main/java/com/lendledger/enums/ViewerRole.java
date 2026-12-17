package com.lendledger.enums;

/**
 * How the logged-in user is related to a record they are looking at.
 * OWNER        = they created it.
 * COUNTERPARTY = someone else created it and the contact is linked to this user
 *                (e.g. Rahim recorded "I lent Karim 500" -> Karim is the counterparty).
 */
public enum ViewerRole {
    OWNER,
    COUNTERPARTY
}
