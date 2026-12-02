package com.lendledger.service.impl;

import com.lendledger.dto.contact.ContactRequest;
import com.lendledger.dto.contact.ContactResponse;
import com.lendledger.entity.Contact;
import com.lendledger.entity.User;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.DuplicateResourceException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.ContactMapper;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.ContactService;
import com.lendledger.util.TextUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Contact (address book) rules:
 * <ul>
 *   <li>Only the owner can see/edit/delete a contact (all lookups use the owner id).</li>
 *   <li>No two contacts of the same owner may share a phone or an email.</li>
 *   <li>If phone/email belongs to a registered user, the contact is linked to that user.</li>
 *   <li>A contact that still has records cannot be deleted.</li>
 * </ul>
 */
@Service
public class ContactServiceImpl implements ContactService {

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final ContactMapper contactMapper;

    public ContactServiceImpl(ContactRepository contactRepository, UserRepository userRepository,
                              TransactionRepository transactionRepository, ContactMapper contactMapper) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.contactMapper = contactMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContactResponse> list(Long ownerId, String search) {
        return contactRepository.search(ownerId, TextUtils.trimToNull(search)).stream()
                .map(contactMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ContactResponse get(Long ownerId, Long contactId) {
        return contactMapper.toResponse(findOwned(ownerId, contactId));
    }

    @Override
    @Transactional
    public ContactResponse create(Long ownerId, ContactRequest request) {
        String phone = TextUtils.trimToNull(request.phone());
        String email = TextUtils.normalizeEmail(request.email());
        checkDuplicates(ownerId, phone, email, null);

        User owner = userRepository.getReferenceById(ownerId);
        Contact contact = new Contact(owner, request.name().trim(), phone, email,
                TextUtils.trimToNull(request.note()));
        refreshLink(contact, ownerId);

        return contactMapper.toResponse(contactRepository.save(contact));
    }

    @Override
    @Transactional
    public ContactResponse update(Long ownerId, Long contactId, ContactRequest request) {
        Contact contact = findOwned(ownerId, contactId);
        String phone = TextUtils.trimToNull(request.phone());
        String email = TextUtils.normalizeEmail(request.email());
        checkDuplicates(ownerId, phone, email, contactId);

        contact.updateDetails(request.name().trim(), phone, email, TextUtils.trimToNull(request.note()));
        refreshLink(contact, ownerId);

        return contactMapper.toResponse(contact);
    }

    @Override
    @Transactional
    public void delete(Long ownerId, Long contactId) {
        Contact contact = findOwned(ownerId, contactId);
        if (transactionRepository.existsByContactId(contactId)) {
            throw new BusinessRuleException("This contact still has lend/borrow records. Delete those records first.");
        }
        contactRepository.delete(contact);
    }

    @Override
    @Transactional
    public void linkExistingContactsTo(User newUser) {
        contactRepository.findUnlinkedMatching(newUser.getId(), newUser.getEmail(), newUser.getPhone())
                .forEach(contact -> contact.linkTo(newUser));
    }

    // ---------- helpers ----------

    private Contact findOwned(Long ownerId, Long contactId) {
        return contactRepository.findByIdAndOwnerId(contactId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact", contactId));
    }

    private void checkDuplicates(Long ownerId, String phone, String email, Long excludeId) {
        if (phone != null && contactRepository.phoneExistsForOwner(ownerId, phone, excludeId)) {
            throw new DuplicateResourceException("You already have a contact with phone " + phone);
        }
        if (email != null && contactRepository.emailExistsForOwner(ownerId, email, excludeId)) {
            throw new DuplicateResourceException("You already have a contact with email " + email);
        }
    }

    /**
     * Link the contact to the registered user with the same email (checked first) or phone.
     * If nobody matches (or it is the owner themself) the link is removed.
     */
    private void refreshLink(Contact contact, Long ownerId) {
        Optional<User> match = Optional.empty();
        if (contact.getEmail() != null) {
            match = userRepository.findByEmailIgnoreCase(contact.getEmail());
        }
        if (match.isEmpty() && contact.getPhone() != null) {
            match = userRepository.findByPhone(contact.getPhone());
        }

        match.filter(user -> !user.getId().equals(ownerId))
                .ifPresentOrElse(contact::linkTo, contact::unlink);
    }
}
