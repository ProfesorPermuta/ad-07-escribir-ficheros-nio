package com.repaso.escribirficheros;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Cuerpo de todas las respuestas de error. errors solo aparece en los errores de validación. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(int status, String error, String message, String path, LocalDateTime timestamp,
                            Map<String, String> errors) {

    public ErrorResponse(int status, String error, String message, String path, LocalDateTime timestamp) {
        this(status, error, message, path, timestamp, null);
    }
}
