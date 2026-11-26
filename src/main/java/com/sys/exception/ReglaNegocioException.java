package com.sys.exception;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Regla de negocio incumplida o dato inválido. Spring MVC la responde como 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ReglaNegocioException extends RuntimeException {
	private static final long serialVersionUID = 1L;


	public ReglaNegocioException(String mensaje) {
		super(mensaje);
	}

	/**
	 * Si la causa es un RAISE EXCEPTION de un procedimiento (SQLSTATE P0001) devuelve una
	 * ReglaNegocioException con su mensaje; en cualquier otro caso devuelve la misma excepción.
	 * Uso: catch (RuntimeException e) { throw ReglaNegocioException.traducir(e); }
	 */
	public static RuntimeException traducir(RuntimeException e) {
		for (Throwable t = e; t != null; t = t.getCause()) {
			if (t instanceof SQLException sql && "P0001".equals(sql.getSQLState())) {
				String m = sql.getMessage();
				if (m != null) {
					int salto = m.indexOf('\n');
					if (salto >= 0) m = m.substring(0, salto); // pgjdbc agrega líneas "Where: ..."
					if (m.startsWith("ERROR:")) m = m.substring(6);
					m = m.trim();
				}
				return new ReglaNegocioException(m);
			}
		}
		return e;
	}
}
