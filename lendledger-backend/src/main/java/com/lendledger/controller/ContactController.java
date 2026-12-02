package com.lendledger.controller;

import com.lendledger.dto.contact.ContactRequest;
import com.lendledger.dto.contact.ContactResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD + search for contacts:
 * GET /api/contacts?search=  |  POST /api/contacts  |  GET/PUT/DELETE /api/contacts/{id}
 */
@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public List<ContactResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestParam(required = false) String search) {
        return contactService.list(principal.getId(), search);
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                  @Valid @RequestBody ContactRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contactService.create(principal.getId(), request));
    }

    @GetMapping("/{id}")
    public ContactResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return contactService.get(principal.getId(), id);
    }

    @PutMapping("/{id}")
    public ContactResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                  @Valid @RequestBody ContactRequest request) {
        return contactService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        contactService.delete(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
