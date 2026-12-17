package com.plantarena.files.presentation.web;

import com.plantarena.files.domain.EmptyFileException;
import com.plantarena.files.domain.FileNotFoundException;
import com.plantarena.files.domain.FileTooLargeException;
import com.plantarena.shared.web.ApiError;
import com.plantarena.shared.web.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class FileExceptionHandler {

    @ExceptionHandler(FileNotFoundException.class)
    public ResponseEntity<ApiError> notFound(FileNotFoundException e, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", e.getMessage(), request);
    }

    @ExceptionHandler(EmptyFileException.class)
    public ResponseEntity<ApiError> empty(EmptyFileException e, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "EMPTY_FILE", e.getMessage(), request);
    }

    @ExceptionHandler({FileTooLargeException.class, MaxUploadSizeExceededException.class})
    public ResponseEntity<ApiError> tooLarge(Exception e, HttpServletRequest request) {
        return respond(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
            "Файл превышает ограничение загрузки 20 MiB", request);
    }

    private ResponseEntity<ApiError> respond(HttpStatus status, String code, String detail,
                                              HttpServletRequest request) {
        String traceId = (String) request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return ResponseEntity.status(status).body(new ApiError(
            URI.create("about:blank"), status.getReasonPhrase(), status.value(), detail,
            URI.create(request.getRequestURI()), code, List.of(), traceId));
    }
}
