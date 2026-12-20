package com.sys.service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * JSON de Registros.datos para la inserción masiva. Solo maneja los tipos que produce Indexador.normalizar:
 * Long, BigDecimal y String. Las claves son ids de campo (números), así que no necesitan escape.
 */
final class JsonDatos {

	private JsonDatos() {}

	static String aTexto(Map<String, Object> datos) {
		StringBuilder sb = new StringBuilder("{");
		boolean primero = true;
		for (Map.Entry<String, Object> e : datos.entrySet()) {
			if (!primero) sb.append(',');
			primero = false;
			sb.append('"').append(e.getKey()).append("\":");
			Object v = e.getValue();
			if (v instanceof BigDecimal b) sb.append(b.toPlainString());
			else if (v instanceof Number n) sb.append(n.toString());
			else cadena(sb, String.valueOf(v));
		}
		return sb.append('}').toString();
	}

	private static void cadena(StringBuilder sb, String s) {
		sb.append('"');
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '"' -> sb.append("\\\"");
				case '\\' -> sb.append("\\\\");
				case '\n' -> sb.append("\\n");
				case '\r' -> sb.append("\\r");
				case '\t' -> sb.append("\\t");
				case '\b' -> sb.append("\\b");
				case '\f' -> sb.append("\\f");
				case 0 -> { }                                   // jsonb no admite U+0000
				default -> {
					if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
					else sb.append(c);
				}
			}
		}
		sb.append('"');
	}
}
