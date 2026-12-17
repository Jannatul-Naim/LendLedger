package com.lendledger.service;

import java.time.LocalDate;

/**
 * The daily due-date work. Called by {@code DueDateScheduler}; kept in a service
 * (with "today" as a parameter) so it is easy to unit test.
 */
public interface DueDateService {

    /** Open records whose due date has passed become OVERDUE. @return how many changed */
    int markOverdueRecords(LocalDate today);

    /** Notify both sides about open records that are due in a few days. @return how many reminders */
    int sendDueSoonReminders(LocalDate today);
}
