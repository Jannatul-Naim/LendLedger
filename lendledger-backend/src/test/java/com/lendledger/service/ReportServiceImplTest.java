package com.lendledger.service;

import com.lendledger.TestData;
import com.lendledger.TestData.Trip;
import com.lendledger.dto.group.SettleUpResponse;
import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.entity.Contact;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.exception.ExternalServiceException;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.fastapi.FastApiClient;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.impl.ReportServiceImpl;
import com.lendledger.service.report.ReportFile;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.lendledger.TestData.DAY;
import static com.lendledger.TestData.KARIM;
import static com.lendledger.TestData.RAHIM;
import static com.lendledger.TestData.TANVIR;
import static com.lendledger.TestData.taka;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Builds real .xlsx files with Apache POI and reads them back to check the content.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    private static final Long GROUP_ID = 10L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    @Mock private TransactionRepository transactionRepository;
    @Mock private GroupExpenseRepository expenseRepository;
    @Mock private GroupSettlementRepository settlementRepository;
    @Mock private ExpenseGroupRepository groupRepository;
    @Mock private FastApiClient fastApiClient;

    private ReportServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new ReportServiceImpl(transactionRepository, expenseRepository, settlementRepository,
                new GroupAccess(groupRepository), fastApiClient, clock);
    }

    private static Workbook open(ReportFile file) throws IOException {
        return new XSSFWorkbook(new ByteArrayInputStream(file.content()));
    }

    private static List<String> sheetNames(Workbook workbook) {
        List<String> names = new ArrayList<>();
        workbook.forEach(sheet -> names.add(sheet.getSheetName()));
        return names;
    }

    private static String text(Sheet sheet, int row, int col) {
        return sheet.getRow(row).getCell(col).getStringCellValue();
    }

    private static double number(Sheet sheet, int row, int col) {
        return sheet.getRow(row).getCell(col).getNumericCellValue();
    }

    /** Find the value next to a label on a "Summary" sheet. */
    private static Row summaryRow(Sheet sheet, String label) {
        for (Row row : sheet) {
            if (row.getCell(0) != null && label.equals(row.getCell(0).getStringCellValue())) return row;
        }
        throw new AssertionError("No row " + label);
    }

    // ===================== records report =====================

    @Test
    void recordsReportShowsEveryRecordFromMySide() throws IOException {
        var rahim = TestData.user("Rahim", RAHIM);
        var karim = TestData.user("Karim", KARIM);

        // my record: I lent Karim 1000, he paid back 400
        Contact karimInMyBook = new Contact(rahim, "Karim Uddin", "01711111111", null, null);
        MoneyTransaction loan = TestData.withId(new MoneyTransaction(rahim, karimInMyBook, TransactionDirection.LEND,
                taka("1000"), DAY, null, "for books", TransactionStatus.ACTIVE), 1L);
        loan.addRepayment(taka("400"), DAY.plusDays(3), "first part");

        // Karim's record: he LENT me a camera -> from my side "I borrowed"
        Contact meInKarimsBook = new Contact(karim, "Rahim", "01722222222", null, null);
        meInKarimsBook.linkTo(rahim);
        ItemTransaction camera = TestData.withId(new ItemTransaction(karim, meInKarimsBook, TransactionDirection.LEND,
                "Camera", null, ItemCondition.GOOD, null, DAY, null, null, TransactionStatus.ACTIVE), 2L);

        when(transactionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<Transaction>(List.of(loan, camera)));

        ReportFile file = service.transactionsReport(RAHIM,
                new TransactionFilter(null, null, null, null, null, null, null), true);

        assertEquals("lendledger-records-2026-12-01.xlsx", file.fileName());
        try (Workbook workbook = open(file)) {
            assertEquals(List.of("Records", "Repayments", "Summary"), sheetNames(workbook));

            Sheet records = workbook.getSheet("Records");
            assertEquals("I lent", text(records, 1, 3));
            assertEquals("Karim Uddin", text(records, 1, 4));
            assertEquals(600.0, number(records, 1, 8));          // remaining
            assertEquals("Me", text(records, 1, 12));
            assertEquals("I borrowed", text(records, 2, 3));
            assertEquals("Karim", text(records, 2, 4));
            assertEquals(camera.getDisplayValue(), text(records, 2, 5));   // polymorphic text
            assertEquals("Karim", text(records, 2, 12));         // recorded by

            Sheet repayments = workbook.getSheet("Repayments");
            assertEquals(2, repayments.getPhysicalNumberOfRows());
            assertEquals(400.0, number(repayments, 1, 4));

            Sheet summary = workbook.getSheet("Summary");
            assertEquals(600.0, summaryRow(summary, "Others owe me").getCell(1).getNumericCellValue());
            assertEquals(1.0, summaryRow(summary, "Items borrowed (not returned)").getCell(1).getNumericCellValue());
        }
    }

    // ===================== group report =====================

    @Test
    void groupReportHasOneShareColumnPerPersonAndSuggestedPayments() throws IOException {
        Trip trip = new Trip();
        when(groupRepository.findForMember(GROUP_ID, KARIM)).thenReturn(Optional.of(trip.group));
        when(expenseRepository.findByGroup(GROUP_ID)).thenReturn(trip.expenses);
        when(settlementRepository.findByGroup(GROUP_ID)).thenReturn(trip.settlements);
        when(fastApiClient.settleUp(any())).thenReturn(new SettleUpResponse(taka("14400"), List.of(), List.of(
                new SettleUpResponse.Transfer(KARIM, "Karim", RAHIM, "Rahim", taka("2100")),
                new SettleUpResponse.Transfer(TANVIR, "Tanvir", RAHIM, "Rahim", taka("700")))));

        ReportFile file = service.groupReport(KARIM, GROUP_ID);

        assertEquals("group-cox-s-bazar-trip-2026-12-01.xlsx", file.fileName());
        try (Workbook workbook = open(file)) {
            assertEquals(List.of("Expenses", "Balances", "Payments", "Suggested payments", "Summary"),
                    sheetNames(workbook));

            Sheet expenses = workbook.getSheet("Expenses");
            assertEquals("Rahim", text(expenses, 0, 5));
            assertEquals("Karim", text(expenses, 0, 6));
            assertEquals("Tanvir", text(expenses, 0, 7));
            assertEquals("Dinner", text(expenses, 2, 1));
            assertEquals(600.0, number(expenses, 2, 6));          // Karim's share of the dinner

            Sheet balances = workbook.getSheet("Balances");
            assertEquals(2800.0, number(balances, 1, 5));
            assertEquals("Owes money", text(balances, 2, 6));

            Sheet suggested = workbook.getSheet("Suggested payments");
            assertEquals("Karim", text(suggested, 1, 0));
            assertEquals(2100.0, number(suggested, 1, 2));
        }
    }

    @Test
    void groupReportStillWorksWhenThePythonServiceIsDown() throws IOException {
        Trip trip = new Trip();
        when(groupRepository.findForMember(GROUP_ID, RAHIM)).thenReturn(Optional.of(trip.group));
        when(expenseRepository.findByGroup(GROUP_ID)).thenReturn(trip.expenses);
        when(settlementRepository.findByGroup(GROUP_ID)).thenReturn(trip.settlements);
        when(fastApiClient.settleUp(any())).thenThrow(new ExternalServiceException("not running"));

        try (Workbook workbook = open(service.groupReport(RAHIM, GROUP_ID))) {
            Sheet suggested = workbook.getSheet("Suggested payments");
            assertEquals("Not available", text(suggested, 0, 0));
            assertTrue(text(suggested, 0, 1).contains("not running"));
        }
    }
}
