package com.lendledger.mapper;

import com.lendledger.dto.contact.ContactResponse;
import com.lendledger.entity.Contact;
import com.lendledger.entity.User;
import org.springframework.stereotype.Component;

/**
 * Converts Contact entities into ContactResponse DTOs.
 */
@Component
public class ContactMapper {

    public ContactResponse toResponse(Contact contact) {
        User linked = contact.getLinkedUser();
        return new ContactResponse(
                contact.getId(),
                contact.getName(),
                contact.getPhone(),
                contact.getEmail(),
                contact.getNote(),
                contact.isLinked(),
                linked != null ? linked.getId() : null,
                linked != null ? linked.getFullName() : null,
                contact.getCreatedAt()
        );
    }
}
