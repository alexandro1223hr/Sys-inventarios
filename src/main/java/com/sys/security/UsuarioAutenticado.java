package com.sys.security;

import org.springframework.security.access.AccessDeniedException;

import com.sys.exception.ReglaNegocioException;

/**
 * Identidad que viaja en el token (y es el "principal" de Spring Security).
 * tipo: DUENO (idusuario) | PERSONAL (idpersonal + idsistema).
 * El dueño no tiene idsistema hasta que selecciona uno (POST /auth/sistema/{id}).
 */
public record UsuarioAutenticado(String correo, String tipo, Integer idusuario, Integer idpersonal, Integer idsistema) {

	public boolean esDueno() {
		return "DUENO".equals(tipo);
	}

	/** Sistema sobre el que se opera. Siempre sale de aquí, nunca de la URL ni del cuerpo de la petición. */
	public int sistema() {
		if (idsistema == null) throw new ReglaNegocioException("Primero selecciona un sistema (POST /auth/sistema/{idsistema})");
		return idsistema;
	}

	/** Solo para el dueño. */
	public int usuario() {
		if (!esDueno() || idusuario == null) throw new AccessDeniedException("Solo el dueño puede hacer esto");
		return idusuario;
	}
}
