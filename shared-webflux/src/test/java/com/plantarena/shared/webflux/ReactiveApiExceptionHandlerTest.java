package com.plantarena.shared.webflux;

import com.plantarena.shared.security.AccessDeniedException;
import com.plantarena.shared.security.NotIdentifiedException;
import com.plantarena.shared.web.ApiError;
import com.plantarena.shared.web.InvalidPaginationException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReactiveApiExceptionHandlerTest {

    @Test
    void includesTheRequestTraceInTheErrorResponse() {
        var config = new SharedWebfluxConfig();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/missing"));
        config.traceIdWebFilter().filter(exchange, request -> Blocking.call(() -> {
            var response = config.reactiveApiExceptionHandler()
                .status(new ResponseStatusException(HttpStatus.NOT_FOUND, "Missing"), request);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(response.getBody().detail()).isEqualTo("Missing");
            assertThat(response.getBody().instance()).isEqualTo(exchange.getRequest().getURI());
            String trace = response.getBody().traceId();
            assertThat(UUID.fromString(trace).toString()).isEqualTo(trace);
            assertThat(request.getResponse().getHeaders().getFirst(TraceIdWebFilter.TRACE_ID_HEADER))
                .isEqualTo(trace);
            return true;
        }).then(Mono.empty())).block();
    }

    @Test
    void mapsApplicationAndRequestFailures() {
        var handler = new ReactiveApiExceptionHandler();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/items"));
        var mismatch = mock(MethodArgumentTypeMismatchException.class);
        when(mismatch.getName()).thenReturn("limit");

        assertError(handler.notIdentified(new NotIdentifiedException("Missing actor"), exchange),
            HttpStatus.UNAUTHORIZED, "NOT_IDENTIFIED");
        assertError(handler.accessDenied(new AccessDeniedException("Denied"), exchange),
            HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        assertError(handler.invalidPagination(new InvalidPaginationException("Negative limit"), exchange),
            HttpStatus.BAD_REQUEST, "INVALID_PAGINATION");
        assertError(handler.unreadable(mock(HttpMessageNotReadableException.class), exchange),
            HttpStatus.BAD_REQUEST, "MALFORMED_BODY");
        assertError(handler.invalidParameter(mismatch, exchange), HttpStatus.BAD_REQUEST, "INVALID_PARAMETER");
        assertError(handler.unexpected(new IllegalStateException("Internal detail"), exchange),
            HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
    }

    @Test
    void preservesFieldErrorsInAValidationResponse() {
        var handler = new ReactiveApiExceptionHandler();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/items"));
        var invalid = mock(MethodArgumentNotValidException.class);
        var binding = new BeanPropertyBindingResult(new Object(), "item");
        binding.addError(new FieldError("item", "title", "is required"));
        when(invalid.getBindingResult()).thenReturn(binding);

        var response = handler.invalid(invalid, exchange);

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(response.getBody().fieldErrors())
            .containsExactly(new ApiError.FieldError("title", "is required"));
    }

    private static void assertError(ResponseEntity<ApiError> response, HttpStatus status, String code) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody().code()).isEqualTo(code);
        assertThat(response.getBody().status()).isEqualTo(status.value());
    }
}
