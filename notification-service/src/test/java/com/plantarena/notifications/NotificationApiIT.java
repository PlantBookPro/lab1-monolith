package com.plantarena.notifications;

import com.jayway.jsonpath.JsonPath;
import com.plantarena.notifications.application.usecase.RecordNotificationUseCase;
import com.plantarena.notifications.domain.NotificationType;
import com.plantarena.support.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationApiIT extends AbstractIntegrationTest {

    private static final String DEMO_HEADER = "X-Demo-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecordNotificationUseCase recordNotification;

    @Test
    void list_unread_count_and_mark_read() throws Exception {
        UUID userId = UUID.randomUUID();
        var created = recordNotification.record(
            userId, NotificationType.MODERATION_APPROVED,
            "Модерация пройдена", "Фикус одобрен", UUID.randomUUID(), "PLANT", UUID.randomUUID());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.unreadCount").value(1));

        String body = mockMvc.perform(get("/api/v1/notifications?unreadOnly=true")
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Total-Count", "1"))
            .andExpect(jsonPath("$[0].id").value(created.id().toString()))
            .andExpect(jsonPath("$[0].read").value(false))
            .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(body, "$[0].id");

        mockMvc.perform(post("/api/v1/notifications/" + id + "/read")
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.read").value(true));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                .header(DEMO_HEADER, userId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.unreadCount").value(0));
    }
}
