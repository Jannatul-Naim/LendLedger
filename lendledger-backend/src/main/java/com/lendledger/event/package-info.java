/**
 * OBSERVER PATTERN - planned for Update 2.
 * <p>
 * Services will publish Spring application events here (e.g. TransactionCreatedEvent,
 * TransactionConfirmedEvent). Listeners react to them and send notifications through
 * the Notifier strategy (WebSocket, browser push). The publishing code will be added to
 * TransactionServiceImpl without changing the entities.
 */
package com.lendledger.event;
