package com.lendledger.event;

import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.ExpenseShare;
import com.lendledger.entity.User;
import com.lendledger.enums.NotificationType;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.NotificationService;
import com.lendledger.util.DisplayFormat;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * OBSERVER PATTERN (Update 3): turns group events into notifications.
 * It reuses the same {@link NotificationService} as the lend/borrow records, so group
 * notifications also arrive live (WebSocket) and as browser push - no new code needed.
 * <p>
 * Like {@link TransactionNotificationListener} it runs after the commit, in a new transaction.
 * The person who did the action is never notified about his own action.
 */
@Component
public class GroupNotificationListener {

    private final ExpenseGroupRepository groupRepository;
    private final GroupExpenseRepository expenseRepository;
    private final GroupSettlementRepository settlementRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public GroupNotificationListener(ExpenseGroupRepository groupRepository, GroupExpenseRepository expenseRepository,
                                     GroupSettlementRepository settlementRepository, UserRepository userRepository,
                                     NotificationService notificationService) {
        this.groupRepository = groupRepository;
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onMemberAdded(GroupMemberAddedEvent event) {
        ExpenseGroup group = groupRepository.findById(event.groupId()).orElse(null);
        User member = userRepository.findById(event.userId()).orElse(null);
        User addedBy = userRepository.findById(event.addedById()).orElse(null);
        if (group == null || member == null || addedBy == null || member.getId().equals(addedBy.getId())) {
            return;
        }
        notificationService.notify(member, NotificationType.GROUP_ADDED, "Added to a group",
                addedBy.getFullName() + " added you to the group \"" + group.getName() + "\".", link(group));
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onExpenseAdded(GroupExpenseAddedEvent event) {
        expenseRepository.findById(event.expenseId()).ifPresent(expense -> {
            ExpenseGroup group = expense.getGroup();
            User creator = expense.getCreatedBy();
            User payer = expense.getPaidBy();
            // "Rahim paid ..." when he added his own expense, otherwise "Rahim added ... paid by Karim"
            String what = payer.getId().equals(creator.getId())
                    ? creator.getFullName() + " paid " + DisplayFormat.taka(expense.getAmount()) + " for \""
                            + expense.getDescription() + "\" in \"" + group.getName() + "\"."
                    : creator.getFullName() + " added \"" + expense.getDescription() + "\" ("
                            + DisplayFormat.taka(expense.getAmount()) + ", paid by " + payer.getFullName()
                            + ") in \"" + group.getName() + "\".";

            boolean payerNotified = false;
            for (ExpenseShare share : expense.getShares()) {
                User user = share.getUser();
                if (user.getId().equals(creator.getId())) continue;
                if (user.getId().equals(payer.getId())) payerNotified = true;
                notificationService.notify(user, NotificationType.GROUP_EXPENSE, "New group expense",
                        what + " Your share: " + DisplayFormat.taka(share.getAmount()) + ".", link(group));
            }
            // the payer may have paid without taking part (e.g. bought a gift for the others)
            if (!payerNotified && !payer.getId().equals(creator.getId())) {
                notificationService.notify(payer, NotificationType.GROUP_EXPENSE, "New group expense",
                        what, link(group));
            }
        });
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onSettlementAdded(GroupSettlementAddedEvent event) {
        settlementRepository.findById(event.settlementId()).ifPresent(s -> {
            ExpenseGroup group = s.getGroup();
            User creator = s.getCreatedBy();
            String amount = DisplayFormat.taka(s.getAmount());
            String where = " in \"" + group.getName() + "\".";
            // the recorder is always one of the two people; tell the OTHER one
            if (creator.getId().equals(s.getFromUser().getId())) {
                notificationService.notify(s.getToUser(), NotificationType.GROUP_SETTLEMENT, "Group payment recorded",
                        creator.getFullName() + " recorded that they paid you " + amount + where, link(group));
            } else {
                notificationService.notify(s.getFromUser(), NotificationType.GROUP_SETTLEMENT, "Group payment recorded",
                        creator.getFullName() + " recorded that you paid them " + amount + where, link(group));
            }
        });
    }

    private static String link(ExpenseGroup group) {
        return "/groups/" + group.getId();
    }
}
