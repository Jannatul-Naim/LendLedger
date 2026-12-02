/**
 * Spring @Scheduled jobs - planned for Update 2.
 * <p>
 * Example: a daily job finds open records whose due date has passed
 * ({@code Transaction#isPastDue}) and calls {@code Transaction#markOverdue()},
 * then sends reminders.
 */
package com.lendledger.scheduler;
