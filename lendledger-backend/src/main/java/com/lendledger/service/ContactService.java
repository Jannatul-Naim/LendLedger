package com.lendledger.service;

import com.lendledger.dto.contact.ContactRequest;
import com.lendledger.dto.contact.ContactResponse;
import com.lendledger.entity.User;

import java.util.List;

/**
 * The logged-in user's address book. Every method receives the owner id so a user
 * can only ever see/change their own contacts.
 */
public interface ContactService {

    /** @param search optional text matched against name, phone and email */
    List<ContactResponse> list(Long ownerId, String search);

    ContactResponse get(Long ownerId, Long contactId);

    ContactResponse create(Long ownerId, ContactRequest request);

    ContactResponse update(Long ownerId, Long contactId, ContactRequest request);

    void delete(Long ownerId, Long contactId);

    /** After registration: link other users' contacts that have this user's email/phone. */
    void linkExistingContactsTo(User newUser);
}
