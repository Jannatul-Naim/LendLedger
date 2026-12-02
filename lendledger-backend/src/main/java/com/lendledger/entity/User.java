package com.lendledger.entity;

import com.lendledger.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * A registered user of LendLedger.
 * <p>
 * ENCAPSULATION: fields are private and only change through meaningful methods
 * (updateProfile, changePassword, changeProfilePhoto). There is no setPassword()
 * that could accidentally store a plain-text password - the service must pass an
 * already-encoded (BCrypt) value.
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(unique = true, length = 20)
    private String phone;

    /** BCrypt hash - never the real password. */
    @Column(nullable = false, length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(20)")
    private Role role;

    @Column(name = "profile_photo_url", length = 255)
    private String profilePhotoUrl;

    /** Required by JPA. Protected so normal code must use the real constructor. */
    protected User() {
    }

    public User(String fullName, String email, String phone, String encodedPassword, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.password = encodedPassword;
        this.role = role;
    }

    // ---------- behaviour ----------

    public void updateProfile(String fullName, String phone) {
        this.fullName = fullName;
        this.phone = phone;
    }

    public void changePassword(String newEncodedPassword) {
        this.password = newEncodedPassword;
    }

    public void changeProfilePhoto(String photoUrl) {
        this.profilePhotoUrl = photoUrl;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    // ---------- getters only ----------

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public String getProfilePhotoUrl() {
        return profilePhotoUrl;
    }
}
