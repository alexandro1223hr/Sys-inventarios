package com.sys.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import com.sys.exception.ReglaNegocioException;
import com.sys.model.Campos;
import com.sys.model.Registros;
import com.sys.model.Registrosindice;
import com.sys.model.Registrosindiceid;

/**
 * Único lugar donde se convierten los valores de un registro dinámico:
 * validación por tipo de campo (antes de guardar el JSON) y construcción de la fila de RegistrosIndice.
 * Lo usan RegistrosServicio (al guardar) y RegistrosindiceServicio (backfill), así ambos indexan igual.
 */
final class Indexador {

	static final int TEXTO_MAX = 2000;
	private static final int INDICE_TEXTO_MAX = 255;
	private static final BigDecimal LIMITE = new BigDecimal("100000000000000"); // 1e14: cabe en numeric(18,4)

	private Indexador() {}

	/** Valida el valor contra el tipo del campo y lo normaliza para el JSON. Devuelve null si viene vacío. */
	static Object normalizar(Campos c, Object valor) {
		if (valor == null) return null;
		String etiqueta = "El campo '" + c.getNombrecampo() + "'";
		return switch (c.getTipocampo()) {
			case "texto", "imagen" -> texto(valor, etiqueta);
			case "numero" -> entero(valor, etiqueta);
			case "decimal" -> numero(valor, etiqueta).setScale(4, RoundingMode.HALF_UP);
			case "fecha" -> fecha(valor, etiqueta);
			default -> throw new ReglaNegocioException(etiqueta + " tiene un tipo no soportado");
		};
	}

	private static String texto(Object valor, String etiqueta) {
		if (!(valor instanceof String s)) throw new ReglaNegocioException(etiqueta + " debe ser texto");
		String t = s.trim();
		if (t.isEmpty()) return null;
		if (t.length() > TEXTO_MAX) {
			throw new ReglaNegocioException(etiqueta + " no puede superar " + TEXTO_MAX + " caracteres");
		}
		return t;
	}

	private static BigDecimal numero(Object valor, String etiqueta) {
		if (!(valor instanceof Number)) throw new ReglaNegocioException(etiqueta + " debe ser un número");
		BigDecimal n;
		try {
			n = new BigDecimal(valor.toString());
		} catch (NumberFormatException e) {
			throw new ReglaNegocioException(etiqueta + " debe ser un número válido");
		}
		if (n.abs().compareTo(LIMITE) >= 0) throw new ReglaNegocioException(etiqueta + " está fuera de rango");
		return n;
	}

	private static Long entero(Object valor, String etiqueta) {
		BigDecimal n = numero(valor, etiqueta);
		if (n.stripTrailingZeros().scale() > 0) throw new ReglaNegocioException(etiqueta + " debe ser un número entero");
		return n.longValue();
	}

	/** Acepta yyyy-MM-dd o yyyy-MM-ddTHH:mm[:ss]. */
	private static String fecha(Object valor, String etiqueta) {
		if (!(valor instanceof String s)) throw new ReglaNegocioException(etiqueta + " debe ser una fecha");
		String t = s.trim();
		if (t.isEmpty()) return null;
		try {
			return t.length() <= 10 ? LocalDate.parse(t).toString() : LocalDateTime.parse(t).toString();
		} catch (DateTimeParseException e) {
			throw new ReglaNegocioException(etiqueta + " debe ser una fecha (yyyy-MM-dd o yyyy-MM-ddTHH:mm)");
		}
	}

	/** Texto como se guarda en el índice: minúsculas y máx. 255. Úsalo también para buscar. */
	static String clave(String texto) {
		String t = texto.trim().toLowerCase(Locale.ROOT);
		return t.length() > INDICE_TEXTO_MAX ? t.substring(0, INDICE_TEXTO_MAX) : t;
	}

	/** Deja en la fila SOLO la columna que corresponde al tipo del campo. El valor puede venir del JSON ya guardado. */
	static void aplicar(Registrosindice fila, Campos c, Object valor) {
		fila.setValortexto(null);
		fila.setValornumero(null);
		fila.setValorfecha(null);
		switch (c.getTipocampo()) {
			case "texto" -> fila.setValortexto(clave(valor.toString()));
			case "numero", "decimal" -> fila.setValornumero(new BigDecimal(valor.toString()).setScale(4, RoundingMode.HALF_UP));
			case "fecha" -> {
				String s = valor.toString();
				fila.setValorfecha(s.length() <= 10 ? LocalDate.parse(s).atStartOfDay() : LocalDateTime.parse(s));
			}
			default -> throw new ReglaNegocioException("El campo '" + c.getNombrecampo() + "' no se puede indexar");
		}
	}

	/** Fila nueva con clave compuesta explícita. El registro ya debe tener idregistro. */
	static Registrosindice nueva(Registros r, Campos c, Object valor) {
		Registrosindice fila = new Registrosindice();
		fila.setId(new Registrosindiceid(r.getIdregistro(), c.getIdcampo()));
		fila.setRegistro(r);
		fila.setCampo(c);
		fila.setModulo(r.getModulo());
		aplicar(fila, c, valor);
		return fila;
	}
}
