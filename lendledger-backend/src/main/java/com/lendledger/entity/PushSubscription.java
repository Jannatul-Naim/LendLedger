package com.lendledger.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One browser that agreed to receive push notifications for a user.
 * The three values come from the browser's PushManager.subscribe():
 * the push service URL (endpoint) and two encryption keys (p256dh, auth).
 */
@Entity
@Table(name = "push_subscriptions")
public class PushSubscription extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, unique = true, length = 500)
    private String endpoint;

    @Column(nullable = false, length = 255)
    private String p256dh;

    @Column(nullable = false, length = 100)
    private String auth;

    protected PushSubscription() {
    }

    public PushSubscription(User user, String endpoint, String p256dh, String auth) {
        this.user = user;
        this.endpoint = endpoint;
        this.p256dh = p256dh;
        this.auth = auth;
    }

    /**
     * The same browser subscribed again (maybe after another user logged in on it):
     * it now belongs to {@code newUser} with fresh keys.
     */
    public void reassign(User newUser, String p256dh, String auth) {
        this.user = newUser;
        this.p256dh = p256dh;
        this.auth = auth;
    }

    public User getUser() {
        return user;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getP256dh() {
        return p256dh;
    }

    public String getAuth() {
        return auth;
    }
}
