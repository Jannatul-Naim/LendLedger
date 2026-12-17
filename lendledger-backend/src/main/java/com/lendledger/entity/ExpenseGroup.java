package com.lendledger.entity;

import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.DuplicateResourceException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A group of users who share expenses (a trip, a flat, a project team ...).
 * <p>
 * ENCAPSULATION: members can only be changed with {@link #addMember} / {@link #removeMember};
 * {@link #getMembers()} is read-only. The owner (creator) is always a member.
 */
@Entity
@Table(name = "expense_groups")
public class ExpenseGroup extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<GroupMember> members = new ArrayList<>();

    protected ExpenseGroup() {
    }

    public ExpenseGroup(User owner, String name, String description) {
        this.owner = owner;
        rename(name, description);
        members.add(new GroupMember(this, owner));
    }

    // ---------- behaviour ----------

    public void rename(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Group name is required");
        }
        this.name = name.trim();
        this.description = description;
    }

    public GroupMember addMember(User user) {
        if (isMember(user.getId())) {
            throw new DuplicateResourceException(user.getFullName() + " is already a member of this group");
        }
        GroupMember member = new GroupMember(this, user);
        members.add(member);
        return member;
    }

    /** Remove a member. The owner cannot leave his own group. */
    public void removeMember(Long userId) {
        if (isOwnedBy(userId)) {
            throw new BusinessRuleException("The owner cannot leave the group - delete the group instead");
        }
        GroupMember member = findMember(userId)
                .orElseThrow(() -> new BusinessRuleException("This user is not a member of the group"));
        members.remove(member);
    }

    public boolean isMember(Long userId) {
        return findMember(userId).isPresent();
    }

    public boolean isOwnedBy(Long userId) {
        return owner != null && owner.getId() != null && owner.getId().equals(userId);
    }

    private Optional<GroupMember> findMember(Long userId) {
        return members.stream().filter(m -> m.getUser().getId().equals(userId)).findFirst();
    }

    // ---------- getters ----------

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public User getOwner() {
        return owner;
    }

    public List<GroupMember> getMembers() {
        return Collections.unmodifiableList(members);
    }

    /** The members as users, in the order they joined. */
    public List<User> getMemberUsers() {
        return members.stream().map(GroupMember::getUser).toList();
    }
}
