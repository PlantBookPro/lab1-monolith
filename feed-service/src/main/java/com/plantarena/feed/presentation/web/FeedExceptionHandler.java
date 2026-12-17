package com.plantarena.feed.presentation.web;

import com.plantarena.feed.application.DependencyUnavailableException;
import com.plantarena.feed.application.FeedCursorExpiredException;
import com.plantarena.feed.application.FeedCursorInvalidException;
import com.plantarena.shared.web.ApiError;
import com.plantarena.shared.webflux.TraceIdWebFilter;
import java.net.URI;
import java.util.List;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;


@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FeedExceptionHandler {

    @ExceptionHandler(FeedCursorInvalidException.class)
    public ResponseEntity<ApiError> cursorInvalid(FeedCursorInvalidException e,
                                                   ServerWebExchange exchange) {
        return respond(HttpStatus.BAD_REQUEST, "FEED_CURSOR_INVALID", e.getMessage(), exchange);
    }

    @ExceptionHandler(FeedCursorExpiredException.class)
    public ResponseEntity<ApiError> cursorExpired(FeedCursorExpiredException e,
                                                   ServerWebExchange exchange) {
        return respond(HttpStatus.GONE, "FEED_CURSOR_EXPIRED", e.getMessage(), exchange);
    }

    @ExceptionHandler(DependencyUnavailableException.class)
    public ResponseEntity<ApiError> dependencyUnavailable(DependencyUnavailableException e,
                                                           ServerWebExchange exchange) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE",
            e.getMessage(), exchange);
    }

    private ResponseEntity<ApiError> respond(HttpStatus status, String code, String detail,
                                             ServerWebExchange exchange) {
        String traceId = (String) exchange.getAttribute(TraceIdWebFilter.TRACE_ID_ATTRIBUTE);
        return ResponseEntity.status(status).body(new ApiError(
            URI.create("about:blank"), status.getReasonPhrase(), status.value(), detail,
            exchange.getRequest().getURI(), code, List.of(), traceId));
    }
}
