package com.lendledger.service.impl;

import com.lendledger.dto.admin.AdminOverviewResponse;
import com.lendledger.dto.admin.AdminUserResponse;
import com.lendledger.dto.common.PageResponse;
import com.lendledger.entity.User;
import com.lendledger.enums.Role;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.repository.ChatMessageRepository;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.NotificationRepository;
import com.lendledger.repository.StatusCount;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.repository.UserCount;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.AdminService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Admin numbers. The per-user counts are loaded with ONE grouped query per kind
 * ("count ... group by user") for the whole page, not one query per user.
 */
@Service
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final TransactionRepository transactionRepository;
    private final ExpenseGroupRepository groupRepository;
    private final GroupExpenseRepository expenseRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final NotificationRepository notificationRepository;

    public AdminServiceImpl(UserRepository userRepository, ContactRepository contactRepository,
                            TransactionRepository transactionRepository, ExpenseGroupRepository groupRepository,
                            GroupExpenseRepository expenseRepository, ChatMessageRepository chatMessageRepository,
                            NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.contactRepository = contactRepository;
        this.transactionRepository = transactionRepository;
        this.groupRepository = groupRepository;
        this.expenseRepository = expenseRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOverviewResponse overview() {
        // every status, also those with 0 records, in the enum's order
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (TransactionStatus status : TransactionStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        for (StatusCount row : transactionRepository.countByStatus()) {
            byStatus.put(row.getStatus().name(), row.getTotal());
        }

        return new AdminOverviewResponse(
                userRepository.count(),
                userRepository.countByRole(Role.ADMIN),
                contactRepository.count(),
                transactionRepository.count(),
                groupRepository.count(),
                expenseRepository.count(),
                chatMessageRepository.count(),
                notificationRepository.count(),
                byStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> users(String search, Pageable pageable) {
        String text = (search == null || search.isBlank()) ? null : search.trim();
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<User> users = userRepository.search(text, page);

        List<Long> ids = users.getContent().stream().map(User::getId).toList();
        Map<Long, Long> records = ids.isEmpty() ? Map.of() : toMap(transactionRepository.countByOwners(ids));
        Map<Long, Long> contacts = ids.isEmpty() ? Map.of() : toMap(contactRepository.countByOwners(ids));
        Map<Long, Long> groups = ids.isEmpty() ? Map.of() : toMap(groupRepository.countMembershipsByUser(ids));

        return PageResponse.from(users, u -> new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(),
                u.getPhone(), u.getRole(), u.getCreatedAt(),
                records.getOrDefault(u.getId(), 0L),
                contacts.getOrDefault(u.getId(), 0L),
                groups.getOrDefault(u.getId(), 0L)));
    }

    private static Map<Long, Long> toMap(List<UserCount> rows) {
        return rows.stream().collect(Collectors.toMap(UserCount::getUserId, UserCount::getTotal));
    }
}
