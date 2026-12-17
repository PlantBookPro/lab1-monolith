package com.plantarena.notifications.presentation.web;

import com.plantarena.notifications.application.usecase.GetUnreadCountUseCase;
import com.plantarena.notifications.application.usecase.ListNotificationsUseCase;
import com.plantarena.notifications.application.usecase.MarkNotificationReadUseCase;
import com.plantarena.shared.security.CurrentActor;
import com.plantarena.shared.security.CurrentActorProvider;
import com.plantarena.shared.web.PaginationParams;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "notifications")
public class NotificationController {

    private final ListNotificationsUseCase listNotifications;
    private final MarkNotificationReadUseCase markNotificationRead;
    private final GetUnreadCountUseCase getUnreadCount;
    private final CurrentActorProvider currentActorProvider;

    @GetMapping
    @Operation(operationId = "notifications-list",
        summary = "Получить уведомления текущего пользователя (с пагинацией и фильтром unreadOnly)")
    public ResponseEntity<List<NotificationResponse>> list(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PaginationParams pagination = PaginationParams.of(page, size);
        CurrentActor actor = currentActorProvider.currentActor();
        ListNotificationsUseCase.NotificationListResult result =
            listNotifications.list(actor, unreadOnly, pagination.page(), pagination.size());
        List<NotificationResponse> body = result.items().stream().map(NotificationResponse::from).toList();
        return ResponseEntity.ok()
            .header("X-Total-Count", Long.toString(result.total()))
            .body(body);
    }

    @GetMapping("/unread-count")
    @Operation(operationId = "notifications-unread-count",
        summary = "Количество непрочитанных уведомлений текущего пользователя")
    public UnreadCountResponse unreadCount() {
        CurrentActor actor = currentActorProvider.currentActor();
        return new UnreadCountResponse(getUnreadCount.unreadCount(actor));
    }

    @PostMapping("/{id}/read")
    @Operation(operationId = "notifications-mark-read",
        summary = "Отметить уведомление прочитанным")
    public NotificationResponse markRead(@PathVariable UUID id) {
        CurrentActor actor = currentActorProvider.currentActor();
        return NotificationResponse.from(markNotificationRead.markRead(actor, id));
    }

    @PostMapping("/read-all")
    @Operation(operationId = "notifications-mark-all-read",
        summary = "Отметить все уведомления текущего пользователя прочитанными")
    public ResponseEntity<Void> markAllRead() {
        CurrentActor actor = currentActorProvider.currentActor();
        markNotificationRead.markAllRead(actor);
        return ResponseEntity.noContent().build();
    }

    public record UnreadCountResponse(long unreadCount) {
    }
}
