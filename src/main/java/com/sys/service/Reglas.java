package com.sys.service;

import java.nio.charset.StandardCharsets;

import com.sys.exception.NoEncontradoException;
import com.sys.exception.ReglaNegocioException;

/** Validaciones comunes de los servicios. */
final class Reglas {

	private Reglas() {}

	static <T> T existe(T obj, String que) {
		if (obj == null) throw new NoEncontradoException(que + " no existe");
		return obj;
	}

	/** Texto obligatorio: recorta espacios y valida el largo máximo de la columna. */
	static String texto(String valor, String campo, int max) {
		if (valor == null || valor.isBlank()) throw new ReglaNegocioException(campo + " es obligatorio");
		String v = valor.trim();
		if (v.length() > max) throw new ReglaNegocioException(campo + " no puede superar " + max + " caracteres");
		return v;
	}

	/** Texto opcional: vacío se guarda como null (necesario para los índices únicos parciales). */
	static String opcional(String valor, String campo, int max) {
		if (valor == null || valor.isBlank()) return null;
		return texto(valor, campo, max);
	}

	static String correo(String valor) {
		String v = texto(valor, "El correo", 100);
		if (!v.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new ReglaNegocioException("El correo no es válido");
		return v;
	}

	/** Contraseña en texto plano: de 8 caracteres a 72 bytes (límite de BCrypt). */
	static String contrasena(String valor) {
		if (valor == null || valor.length() < 8) {
			throw new ReglaNegocioException("La contraseña debe tener al menos 8 caracteres");
		}
		if (valor.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ReglaNegocioException("La contraseña es demasiado larga");
		}
		return valor;
	}
}
