package com.capitalhumano.backend.excepciones;

import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.capitalhumano.backend.dto.ResultadoValidacionDTO;

/**
 * Manejo centralizado de errores: convierte las excepciones lanzadas por los gestores (o por el framework)
 * en un {@link ResultadoValidacionDTO} dentro de un {@link ResponseEntity}, sin repetir
 * {@code @ExceptionHandler} en cada controlador.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ResultadoValidacionDTO> handleReglaNegocio(ReglaNegocioException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, ex);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ResultadoValidacionDTO> handleNoEncontrado(RecursoNoEncontradoException ex) {
        return respuesta(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(AutenticacionException.class)
    public ResponseEntity<ResultadoValidacionDTO> handleAutenticacion(AutenticacionException ex) {
        return respuesta(HttpStatus.UNAUTHORIZED, ex);
    }

    /** Errores de las anotaciones de Bean Validation (@Valid) sobre el cuerpo del request. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResultadoValidacionDTO> handleValidacionEntrada(MethodArgumentNotValidException ex) {
        List<String> detalles = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getDefaultMessage() != null ? e.getDefaultMessage() : e.getField() + " no es válido.")
                .distinct()
                .collect(Collectors.toList());
        return build(HttpStatus.BAD_REQUEST, "VALIDACION_ENTRADA", "Los datos ingresados no son válidos.", detalles);
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ResultadoValidacionDTO> handleRequestMalFormado(Exception ex) {
        return build(HttpStatus.BAD_REQUEST, "REQUEST_INVALIDO",
                "La solicitud está mal formada o le faltan parámetros.", List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ResultadoValidacionDTO> handleIntegridad(DataIntegrityViolationException ex) {
        LOG.warn("Violacion de integridad: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "CONFLICTO_DATOS",
                "La operación entra en conflicto con datos existentes (por ejemplo, un valor duplicado).", List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResultadoValidacionDTO> handleGenerico(Exception ex) {
        LOG.error("Error no controlado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO",
                "Ocurrió un error inesperado. Intente nuevamente más tarde.", List.of());
    }

    private ResponseEntity<ResultadoValidacionDTO> respuesta(HttpStatus status, DominioException ex) {
        return build(status, ex.getCodigo(), ex.getMessage(), ex.getDetalles());
    }

    private ResponseEntity<ResultadoValidacionDTO> build(HttpStatus status, String codigo, String mensaje,
            List<String> detalles) {
        return ResponseEntity.status(status)
                .body(ResultadoValidacionDTO.error(codigo, mensaje, detalles, status.value()));
    }
}
