package com.lendledger.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A person the owner lends to / borrows from.
 * <p>
 * A contact can optionally be linked to a REGISTERED user (linkedUser) when the
 * phone or email matches. In Update 2 this link is used so the other person can
 * confirm records and chat.
 */
@Entity
@Table(name = "contacts")
public class Contact extends BaseEntity {

    /** The user who created this contact (it is in THEIR address book). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 20)
    private String phone;

    @Column(length = 150)
    private String email;

    @Column(length = 500)
    private String note;

    /** The registered LendLedger user this contact represents (may be null). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_user_id")
    private User linkedUser;

    protected Contact() {
    }

    public Contact(User owner, String name, String phone, String email, String note) {
        this.owner = owner;
        updateDetails(name, phone, email, note);
    }

    // ---------- behaviour ----------

    public void updateDetails(String name, String phone, String email, String note) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.note = note;
    }

    /** Link this contact to a registered user. A user cannot be linked to themselves. */
    public void linkTo(User user) {
        if (user != null && owner != null && user.getId() != null && user.getId().equals(owner.getId())) {
            throw new IllegalArgumentException("A contact cannot be linked to its own owner");
        }
        this.linkedUser = user;
    }

    public void unlink() {
        this.linkedUser = null;
    }

    public boolean isLinked() {
        return linkedUser != null;
    }

    public boolean isOwnedBy(Long userId) {
        return owner != null && owner.getId() != null && owner.getId().equals(userId);
    }

    // ---------- getters ----------

    public User getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getNote() {
        return note;
    }

    public User getLinkedUser() {
        return linkedUser;
    }
}
