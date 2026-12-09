package com.yisoft.backlog.common.error;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce los errores de negocio y de validación a respuestas ProblemDetail (RFC 9457).
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ExcepcionNegocio.class)
    public ProblemDetail manejarNegocio(ExcepcionNegocio excepcion) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(excepcion.estado(), excepcion.getMessage());
        problema.setTitle(excepcion.titulo());
        if (!excepcion.errores().isEmpty()) {
            problema.setProperty("errores", excepcion.errores());
        }
        return problema;
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException excepcion,
            HttpHeaders headers, HttpStatusCode estado, WebRequest solicitud) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud no es JSON válido o contiene un valor no permitido");
        problema.setTitle("Solicitud inválida");
        return ResponseEntity.badRequest().headers(headers).body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException excepcion,
            HttpHeaders headers, HttpStatusCode estado, WebRequest solicitud) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE,
                "Cada archivo puede pesar hasta 5 MB y la carga completa hasta 20 MB");
        problema.setTitle("Archivo demasiado grande");
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).headers(headers).body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException excepcion, HttpHeaders headers,
            HttpStatusCode estado, WebRequest solicitud) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "El valor '" + excepcion.getValue() + "' no es válido para '" + excepcion.getPropertyName() + "'");
        problema.setTitle("Solicitud inválida");
        return ResponseEntity.badRequest().headers(headers).body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException excepcion,
            HttpHeaders headers, HttpStatusCode estado, WebRequest solicitud) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ParameterValidationResult resultado : excepcion.getParameterValidationResults()) {
            String parametro = resultado.getMethodParameter().getParameterName();
            resultado.getResolvableErrors().forEach(error -> errores.putIfAbsent(parametro, error.getDefaultMessage()));
        }
        return ResponseEntity.badRequest().headers(headers).body(solicitudInvalida("Hay parámetros inválidos", errores));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException excepcion,
            HttpHeaders headers, HttpStatusCode estado, WebRequest solicitud) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : excepcion.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().headers(headers)
                .body(solicitudInvalida("La solicitud tiene campos inválidos", errores));
    }

    private static ProblemDetail solicitudInvalida(String detalle, Map<String, String> errores) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problema.setTitle("Solicitud inválida");
        problema.setProperty("errores", errores);
        return problema;
    }
}
