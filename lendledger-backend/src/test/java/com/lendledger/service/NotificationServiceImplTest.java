package com.lendledger.service;

import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.entity.Notification;
import com.lendledger.entity.User;
import com.lendledger.enums.NotificationType;
import com.lendledger.enums.Role;
import com.lendledger.mapper.NotificationMapper;
import com.lendledger.repository.NotificationRepository;
import com.lendledger.service.impl.NotificationServiceImpl;
import com.lendledger.service.notifier.Notifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * STRATEGY pattern test: the service does not know which channels exist,
 * it just calls every Notifier - and one broken channel must not stop the others.
 */
@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private Notifier webSocket;
    @Mock private Notifier push;

    @Test
    void savesAndSendsThroughEveryChannel_evenIfOneFails() {
        NotificationServiceImpl service = new NotificationServiceImpl(notificationRepository,
                new NotificationMapper(), List.of(webSocket, push));
        User karim = new User("Karim", "karim@test.com", null, "hash", Role.USER);

        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        when(webSocket.channelName()).thenReturn("websocket");
        doThrow(new RuntimeException("socket closed")).when(webSocket).send(eq(karim), any());

        NotificationResponse response = service.notify(karim, NotificationType.REMINDER,
                "Reminder", "Please return the camera", "/transactions/5");

        assertEquals("Reminder", response.title());
        verify(notificationRepository).save(any(Notification.class));
        verify(webSocket).send(eq(karim), any(NotificationResponse.class));
        verify(push).send(eq(karim), any(NotificationResponse.class));   // still called
    }
}
