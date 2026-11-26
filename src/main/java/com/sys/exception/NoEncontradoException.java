package com.sys.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** El recurso no existe (o no pertenece al sistema del usuario). Spring MVC la responde como 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NoEncontradoException extends RuntimeException {
	private static final long serialVersionUID = 1L;


	public NoEncontradoException(String mensaje) {
		super(mensaje);
	}
}
