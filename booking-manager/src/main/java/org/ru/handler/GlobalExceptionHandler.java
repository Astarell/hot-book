package org.ru.handler;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.ru.handler.exception.BookingManagerServiceException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BookingManagerServiceException.class)
    public ResponseEntity<ErrorResponseInfo> handleServiceException(BookingManagerServiceException e) {
        log.warn("Business error [{}]: {}", e.getStatus().value(), e.getMessage());
        return ResponseEntity.status(e.getStatus())
                .body(new ErrorResponseInfo(e.getMessage(), e.getDetails()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseInfo> handleConstraintViolation(ConstraintViolationException e) {
        List<DetailsInfo> details = e.getConstraintViolations().stream()
                .map(violation -> new DetailsInfo(
                        violation.getPropertyPath().toString(),
                        violation.getMessage()))
                .toList();
        return ResponseEntity.badRequest()
                .body(new ErrorResponseInfo("Ошибка валидации параметров запроса", details));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseInfo> handleAuthentication(AuthenticationException e) {
        log.warn("Authentication failed: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponseInfo("Неверные учетные данные", null));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseInfo> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponseInfo("Недостаточно полномочий для выполнения операции", null));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseInfo> handleDataIntegrity(DataIntegrityViolationException e) {
        log.warn("Data integrity violation", e);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponseInfo("Нарушение целостности данных", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseInfo> handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponseInfo("Внутренняя ошибка сервера", null));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        List<DetailsInfo> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toDetails)
                .toList();
        return handleExceptionInternal(ex,
                new ErrorResponseInfo("Ошибка валидации запроса", details),
                headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
                                                                            HttpHeaders headers,
                                                                            HttpStatusCode status,
                                                                            WebRequest request) {
        List<DetailsInfo> details = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new DetailsInfo(
                                result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())))
                .toList();
        return handleExceptionInternal(ex,
                new ErrorResponseInfo("Ошибка валидации параметров запроса", details),
                headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode,
                                                             WebRequest request) {
        ErrorResponseInfo response;
        if (body instanceof ErrorResponseInfo info) {
            response = info;
        } else if (body instanceof ProblemDetail problem) {
            response = new ErrorResponseInfo(problem.getDetail(), null);
        } else {
            response = new ErrorResponseInfo(ex.getMessage(), null);
        }
        return new ResponseEntity<>(response, headers, statusCode);
    }

    private DetailsInfo toDetails(FieldError fieldError) {
        return new DetailsInfo(fieldError.getField(), fieldError.getDefaultMessage());
    }
}
