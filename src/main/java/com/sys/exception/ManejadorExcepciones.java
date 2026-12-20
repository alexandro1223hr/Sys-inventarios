package com.sys.exception;

import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Todas las respuestas de error llevan el mismo formato: {"mensaje": "..."} */
@RestControllerAdvice
public class ManejadorExcepciones {

	@ExceptionHandler(ReglaNegocioException.class)
	public ResponseEntity<Map<String, String>> regla(ReglaNegocioException e) {
		return respuesta(HttpStatus.BAD_REQUEST, e.getMessage());
	}

	@ExceptionHandler(NoEncontradoException.class)
	public ResponseEntity<Map<String, String>> noEncontrado(NoEncontradoException e) {
		return respuesta(HttpStatus.NOT_FOUND, e.getMessage());
	}

	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<Map<String, String>> credenciales(BadCredentialsException e) {
		return respuesta(HttpStatus.UNAUTHORIZED, e.getMessage());
	}

	// Choque con un índice único (incluye carreras que las validaciones previas no alcanzan a ver)
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, String>> integridad(DataIntegrityViolationException e) {
		String causa = String.valueOf(e.getMostSpecificCause().getMessage()).toLowerCase();
		String mensaje;
		if (causa.contains("ux_usuarios_correo") || causa.contains("ux_personal_correo")) mensaje = "El correo ya está registrado";
		else if (causa.contains("ux_productos_codigoqr")) mensaje = "Ya existe un producto con ese código QR";
		else if (causa.contains("ux_modulos_nombre")) mensaje = "Ya existe un módulo con ese nombre";
		else if (causa.contains("ux_campos_nombre")) mensaje = "Ya existe un campo con ese nombre en el módulo";
		else mensaje = "El dato ya existe o no cumple una restricción de la base de datos";
		return respuesta(HttpStatus.CONFLICT, mensaje);
	}

	// El archivo (imagen o Excel) excede spring.servlet.multipart.max-file-size (se rechaza antes de llegar al controlador)
	@SuppressWarnings("deprecation")
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<Map<String, String>> archivoGrande(MaxUploadSizeExceededException e) {
		return respuesta(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera el tamaño máximo de 5 MB");
	}

	// Cloudinary no respondió o rechazó la subida
	@ExceptionHandler(ServicioExternoException.class)
	public ResponseEntity<Map<String, String>> servicioExterno(ServicioExternoException e) {
		return respuesta(HttpStatus.BAD_GATEWAY, e.getMessage());
	}

	private ResponseEntity<Map<String, String>> respuesta(HttpStatus estado, String mensaje) {
		return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje == null ? "Error" : mensaje));
	}
}
