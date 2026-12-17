package com.plantarena.notifications.presentation.web;

import com.plantarena.notifications.domain.NotificationNotFoundException;
import com.plantarena.shared.web.ApiError;
import com.plantarena.shared.web.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class NotificationExceptionHandler {

    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotificationNotFoundException e, HttpServletRequest request) {
        String traceId = (String) request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
            URI.create("about:blank"), HttpStatus.NOT_FOUND.getReasonPhrase(),
            HttpStatus.NOT_FOUND.value(), e.getMessage(),
            URI.create(request.getRequestURI()), "NOTIFICATION_NOT_FOUND", List.of(), traceId));
    }
}
