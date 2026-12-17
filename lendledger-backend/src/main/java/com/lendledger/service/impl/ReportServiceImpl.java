package com.lendledger.service.impl;

import com.lendledger.dto.group.SettleUpResponse;
import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.ExpenseShare;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Repayment;
import com.lendledger.entity.Transaction;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.exception.ApiException;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.ReportService;
import com.lendledger.service.fastapi.FastApiClient;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.group.GroupBalanceCalculator;
import com.lendledger.service.group.GroupBalanceCalculator.Balance;
import com.lendledger.service.report.ExcelSheet;
import com.lendledger.service.report.ExcelStyles;
import com.lendledger.service.report.KeyValueSheet;
import com.lendledger.service.report.ReportFile;
import com.lendledger.util.Perspective;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.lendledger.repository.TransactionSpecifications.dateFrom;
import static com.lendledger.repository.TransactionSpecifications.dateTo;
import static com.lendledger.repository.TransactionSpecifications.hasContact;
import static com.lendledger.repository.TransactionSpecifications.hasDirection;
import static com.lendledger.repository.TransactionSpecifications.hasStatus;
import static com.lendledger.repository.TransactionSpecifications.hasType;
import static com.lendledger.repository.TransactionSpecifications.matchesText;
import static com.lendledger.repository.TransactionSpecifications.matchesTextShared;
import static com.lendledger.repository.TransactionSpecifications.ownedBy;
import static com.lendledger.repository.TransactionSpecifications.sharedWith;

/**
 * Builds the Excel reports with Apache POI.
 * <p>
 * The column layout of each sheet is described with the small {@link ExcelSheet} builder,
 * so this class only says WHAT goes in each column, not how POI cells are created.
 */
@Service
public class ReportServiceImpl implements ReportService {

    /** Protects the server from building a gigantic file. */
    static final int MAX_ROWS = 5000;

    private final TransactionRepository transactionRepository;
    private final GroupExpenseRepository expenseRepository;
    private final GroupSettlementRepository settlementRepository;
    private final GroupAccess groupAccess;
    private final FastApiClient fastApiClient;
    private final Clock clock;

    public ReportServiceImpl(TransactionRepository transactionRepository, GroupExpenseRepository expenseRepository,
                             GroupSettlementRepository settlementRepository, GroupAccess groupAccess,
                             FastApiClient fastApiClient, Clock clock) {
        this.transactionRepository = transactionRepository;
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.groupAccess = groupAccess;
        this.fastApiClient = fastApiClient;
        this.clock = clock;
    }

    // =====================================================================
    //  Lend / borrow records
    // =====================================================================

    /** One record together with the viewer's side of it. */
    private record RecordRow(Transaction tx, Perspective view) {
        MoneyTransaction money() {
            return tx instanceof MoneyTransaction m ? m : null;
        }
    }

    /** One repayment together with its record. */
    private record RepaymentRow(RecordRow record, Repayment repayment) {
    }

    @Override
    @Transactional(readOnly = true)
    public ReportFile transactionsReport(Long userId, TransactionFilter filter, boolean includeShared) {
        Page<Transaction> page = transactionRepository.findAll(reportSpec(userId, filter, includeShared),
                PageRequest.of(0, MAX_ROWS, Sort.by(Sort.Direction.DESC, "transactionDate", "id")));
        List<RecordRow> rows = page.getContent().stream()
                .map(tx -> new RecordRow(tx, Perspective.of(tx, userId)))
                .toList();

        List<RepaymentRow> repayments = new ArrayList<>();
        for (RecordRow row : rows) {
            if (row.money() != null) {
                row.money().getRepayments().forEach(r -> repayments.add(new RepaymentRow(row, r)));
            }
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            ExcelStyles styles = new ExcelStyles(workbook);

            new ExcelSheet<RecordRow>()
                    .number("Record #", r -> r.tx().getId())
                    .date("Date", r -> r.tx().getTransactionDate())
                    .text("Type", r -> capitalize(r.tx().getType().name()))
                    .text("My side", r -> r.view().direction() == TransactionDirection.LEND ? "I lent" : "I borrowed")
                    .text("Person", r -> r.view().personName())
                    .text("What", r -> r.tx().getDisplayValue())                    // polymorphism
                    .money("Amount", r -> r.money() == null ? null : r.money().getAmount())
                    .money("Paid back", r -> r.money() == null ? null : r.money().getPaidAmount())
                    .money("Remaining", r -> r.money() == null ? null : r.money().getRemainingAmount())
                    .date("Due / return date", r -> r.tx().getDueDate())
                    .text("Returned on", r -> r.tx() instanceof ItemTransaction item && item.getReturnedDate() != null
                            ? item.getReturnedDate().toString() : null)
                    .text("Status", r -> capitalize(r.tx().getStatus().name()))
                    .text("Recorded by", r -> r.view().shared() ? r.tx().getOwner().getFullName() : "Me")
                    .text("Note", r -> r.tx().getNote())
                    .write(workbook, styles, "Records", rows);

            new ExcelSheet<RepaymentRow>()
                    .number("Record #", r -> r.record().tx().getId())
                    .text("Person", r -> r.record().view().personName())
                    .text("My side", r -> r.record().view().direction() == TransactionDirection.LEND
                            ? "They paid me back" : "I paid back")
                    .date("Paid on", r -> r.repayment().getPaidDate())
                    .money("Amount", r -> r.repayment().getAmount())
                    .text("Note", r -> r.repayment().getNote())
                    .write(workbook, styles, "Repayments", repayments);

            writeSummary(workbook, styles, rows, filter, includeShared, page.getTotalElements());
            return new ReportFile("lendledger-records-" + LocalDate.now(clock) + ".xlsx", toBytes(workbook));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create the Excel file", e);
        }
    }

    /** My own records + (optionally) records shared with me, with the filters from the records page. */
    private Specification<Transaction> reportSpec(Long userId, TransactionFilter filter, boolean includeShared) {
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new BusinessRuleException("'from' date must be before or equal to 'to' date");
        }
        TransactionDirection direction = filter.direction();

        Specification<Transaction> mine = Specification.where(ownedBy(userId))
                .and(hasDirection(direction))
                .and(hasContact(filter.contactId()))
                .and(matchesText(filter.q()));
        Specification<Transaction> visible = mine;

        // a contact filter means "records with this contact of mine" - shared records have no such contact
        if (includeShared && filter.contactId() == null) {
            Specification<Transaction> shared = Specification.where(sharedWith(userId))
                    .and(hasDirection(direction == null ? null : direction.opposite()))   // seen from my side
                    .and(matchesTextShared(filter.q()));
            visible = mine.or(shared);
        }

        return Specification.where(visible)
                .and(hasType(filter.type()))
                .and(hasStatus(filter.status()))
                .and(dateFrom(filter.from()))
                .and(dateTo(filter.to()));
    }

    private void writeSummary(Workbook workbook, ExcelStyles styles, List<RecordRow> rows, TransactionFilter filter,
                              boolean includeShared, long totalMatching) {
        BigDecimal owedToMe = BigDecimal.ZERO;
        BigDecimal iOwe = BigDecimal.ZERO;
        long itemsLentOut = 0;
        long itemsBorrowed = 0;
        Map<TransactionStatus, Long> byStatus = new EnumMap<>(TransactionStatus.class);

        for (RecordRow row : rows) {
            byStatus.merge(row.tx().getStatus(), 1L, Long::sum);
            if (!row.tx().isOpen()) continue;
            boolean lent = row.view().direction() == TransactionDirection.LEND;
            if (row.money() != null) {
                if (lent) owedToMe = owedToMe.add(row.money().getRemainingAmount());
                else iOwe = iOwe.add(row.money().getRemainingAmount());
            } else if (lent) {
                itemsLentOut++;
            } else {
                itemsBorrowed++;
            }
        }

        KeyValueSheet sheet = new KeyValueSheet(workbook, styles, "Summary")
                .title("LendLedger - records report")
                .row("Created on", LocalDate.now(clock).toString())
                .row("Records in this report", rows.size());
        if (totalMatching > rows.size()) {
            sheet.row("Note", "Only the newest " + MAX_ROWS + " of " + totalMatching + " records are included");
        }

        sheet.section("Filters")
                .row("Type", filter.type() == null ? "All" : capitalize(filter.type().name()))
                .row("My side", filter.direction() == null ? "All"
                        : filter.direction() == TransactionDirection.LEND ? "I lent" : "I borrowed")
                .row("Status", filter.status() == null ? "All" : capitalize(filter.status().name()))
                .row("From", filter.from() == null ? "-" : filter.from().toString())
                .row("To", filter.to() == null ? "-" : filter.to().toString())
                .row("Search", filter.q() == null || filter.q().isBlank() ? "-" : filter.q())
                .row("Shared records", includeShared && filter.contactId() == null ? "Included" : "Not included");

        sheet.section("Open balances (Taka)")
                .row("Others owe me", owedToMe)
                .row("I owe others", iOwe)
                .row("Net", owedToMe.subtract(iOwe))
                .row("Items lent out (not returned)", itemsLentOut)
                .row("Items borrowed (not returned)", itemsBorrowed);

        sheet.section("Records per status");
        for (TransactionStatus status : TransactionStatus.values()) {
            sheet.row(capitalize(status.name()), byStatus.getOrDefault(status, 0L));
        }
    }

    // =====================================================================
    //  Group report
    // =====================================================================

    @Override
    @Transactional(readOnly = true)
    public ReportFile groupReport(Long userId, Long groupId) {
        ExpenseGroup group = groupAccess.requireMember(groupId, userId);
        List<GroupExpense> expenses = expenseRepository.findByGroup(groupId);
        List<GroupSettlement> settlements = settlementRepository.findByGroup(groupId);
        List<Balance> balances = GroupBalanceCalculator.calculate(group.getMemberUsers(), expenses, settlements);

        try (Workbook workbook = new XSSFWorkbook()) {
            ExcelStyles styles = new ExcelStyles(workbook);

            // Expenses: fixed columns + one column per person with his share
            ExcelSheet<GroupExpense> expenseSheet = new ExcelSheet<GroupExpense>()
                    .date("Date", GroupExpense::getExpenseDate)
                    .text("Description", GroupExpense::getDescription)
                    .text("Paid by", e -> e.getPaidBy().getFullName())
                    .money("Amount", GroupExpense::getAmount)
                    .text("Split", e -> capitalize(e.getSplitType().name()));
            for (Balance b : balances) {
                Long personId = b.user().getId();
                expenseSheet.money(b.user().getFullName(), e -> shareOf(e, personId));
            }
            expenseSheet.text("Note", GroupExpense::getNote)
                    .write(workbook, styles, "Expenses", expenses);

            new ExcelSheet<Balance>()
                    .text("Person", b -> b.user().getFullName() + (b.member() ? "" : " (left)"))
                    .money("Paid", Balance::paid)
                    .money("Share", Balance::share)
                    .money("Paid back to others", Balance::settlementsSent)
                    .money("Received back", Balance::settlementsReceived)
                    .money("Net", Balance::net)
                    .text("Status", b -> b.net().signum() > 0 ? "Gets money back"
                            : b.net().signum() < 0 ? "Owes money" : "Settled")
                    .write(workbook, styles, "Balances", balances);

            new ExcelSheet<GroupSettlement>()
                    .date("Date", GroupSettlement::getSettledDate)
                    .text("From", s -> s.getFromUser().getFullName())
                    .text("To", s -> s.getToUser().getFullName())
                    .money("Amount", GroupSettlement::getAmount)
                    .text("Recorded by", s -> s.getCreatedBy().getFullName())
                    .text("Note", GroupSettlement::getNote)
                    .write(workbook, styles, "Payments", settlements);

            writeSuggestedPayments(workbook, styles, group, expenses, settlements);

            new KeyValueSheet(workbook, styles, "Summary")
                    .title("LendLedger - group \"" + group.getName() + "\"")
                    .row("Created on", LocalDate.now(clock).toString())
                    .row("Owner", group.getOwner().getFullName())
                    .row("Members", group.getMembers().size())
                    .row("Expenses", expenses.size())
                    .row("Total spent (Taka)", GroupBalanceCalculator.totalExpenses(expenses))
                    .row("Payments recorded", settlements.size());

            return new ReportFile("group-" + slug(group.getName()) + "-" + LocalDate.now(clock) + ".xlsx",
                    toBytes(workbook));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create the Excel file", e);
        }
    }

    /** "Who pays whom" from the Python service. The report still works when that service is down. */
    private void writeSuggestedPayments(Workbook workbook, ExcelStyles styles, ExpenseGroup group,
                                        List<GroupExpense> expenses, List<GroupSettlement> settlements) {
        try {
            SettleUpResponse result = fastApiClient.settleUp(
                    SettleUpServiceImpl.buildRequest(group, expenses, settlements));
            new ExcelSheet<SettleUpResponse.Transfer>()
                    .text("Who pays", SettleUpResponse.Transfer::fromName)
                    .text("To whom", SettleUpResponse.Transfer::toName)
                    .money("Amount", SettleUpResponse.Transfer::amount)
                    .write(workbook, styles, "Suggested payments", result.transfers());
        } catch (ApiException e) {
            new KeyValueSheet(workbook, styles, "Suggested payments")
                    .row("Not available", e.getMessage());
        }
    }

    private static BigDecimal shareOf(GroupExpense expense, Long userId) {
        return expense.getShares().stream()
                .filter(s -> s.getUser().getId().equals(userId))
                .map(ExpenseShare::getAmount)
                .findFirst()
                .orElse(null);
    }

    // =====================================================================
    //  helpers
    // =====================================================================

    private static byte[] toBytes(Workbook workbook) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        workbook.write(out);
        return out.toByteArray();
    }

    /** PARTIALLY_PAID -> "Partially paid" */
    static String capitalize(String enumName) {
        String text = enumName.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** "Cox's Bazar Trip" -> "cox-s-bazar-trip" (safe for a file name) */
    static String slug(String name) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return slug.isEmpty() ? "group" : slug;
    }
}
