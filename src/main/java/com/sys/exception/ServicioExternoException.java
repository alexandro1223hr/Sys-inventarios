package com.sys.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Falló un servicio externo (por ejemplo Cloudinary). Spring MVC la responde como 502. */
@ResponseStatus(HttpStatus.BAD_GATEWAY)
public class ServicioExternoException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public ServicioExternoException(String mensaje) {
		super(mensaje);
	}
}
