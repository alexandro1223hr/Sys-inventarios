package com.sys.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.sys.exception.ReglaNegocioException;
import com.sys.model.Campos;

/**
 * Convierte lo leído del Excel en campos y registros: nombra las columnas, detecta su tipo y valida
 * cada valor con las mismas reglas que RegistrosServicio (Indexador.normalizar). No toca la base de datos.
 */
final class ImportacionPlan {

	static final Set<String> TIPOS = Set.of("texto", "numero", "decimal", "fecha");
	private static final BigDecimal LIMITE = new BigDecimal("100000000000000"); // 1e14, igual que Indexador
	private static final int MAX_ERRORES = 10;
	private static final int NOMBRE_MAX = 50;
	private static final long TEXTO_TOTAL_MAX = 20_000_000; // caracteres de texto en todo el archivo (una celda repetida miles de veces pesaría mucho)

	record Columna(int indice, String nombre, String tipo, boolean filtrable) {}
	/** valores va alineado con columnas: ya validados y normalizados (null = vacío). */
	record FilaPlan(int numero, Object[] valores) {}

	final String hoja;
	final int filaCabecera;
	final List<Columna> columnas = new ArrayList<>();
	final List<FilaPlan> filas = new ArrayList<>();
	final List<String> advertencias = new ArrayList<>();

	private ImportacionPlan(String hoja, int filaCabecera) {
		this.hoja = hoja;
		this.filaCabecera = filaCabecera;
	}

	static ImportacionPlan crear(ExcelLector.Hoja h, Map<String, String> tiposForzados) {
		ImportacionPlan plan = new ImportacionPlan(h.nombre(), h.filaCabecera());

		// ---- 1. Columnas: una por cada celda de cabecera con contenido
		Set<String> usados = new HashSet<>();
		Map<Integer, String> originales = new HashMap<>();   // nombre limpio (sin deduplicar) por columna
		List<Integer> indices = new ArrayList<>();
		List<String> nombres = new ArrayList<>();
		for (int i = 0; i < h.cabeceras().length; i++) {
			Object c = h.cabeceras()[i];
			if (c == null) continue;
			String limpio = texto(c).trim().replaceAll("\\s+", " ");
			if (limpio.isEmpty()) continue;
			originales.put(i, limpio);
			String nombre = limpio;
			if (nombre.length() > NOMBRE_MAX) {
				nombre = nombre.substring(0, NOMBRE_MAX).trim();
				plan.advertencias.add("La cabecera '" + limpio + "' superaba " + NOMBRE_MAX + " caracteres y se acortó");
			}
			String unico = nombre;
			for (int n = 2; !usados.add(unico.toLowerCase(Locale.ROOT)); n++) {
				String sufijo = " " + n;
				unico = nombre.substring(0, Math.min(nombre.length(), NOMBRE_MAX - sufijo.length())).trim() + sufijo;
			}
			if (!unico.equals(nombre)) plan.advertencias.add("La cabecera '" + nombre + "' estaba repetida: se renombró a '" + unico + "'");
			indices.add(i);
			nombres.add(unico);
		}
		if (indices.isEmpty()) throw new ReglaNegocioException("No se encontraron cabeceras en la fila " + h.filaCabecera());

		// ---- 2. Tipos forzados por el usuario: deben corresponder a alguna cabecera
		Map<String, String> forzados = new HashMap<>();
		if (tiposForzados != null) {
			Set<String> existentes = new HashSet<>();
			for (String o : originales.values()) existentes.add(o.toLowerCase(Locale.ROOT));
			for (Map.Entry<String, String> e : tiposForzados.entrySet()) {
				if (existentes.contains(e.getKey())) forzados.put(e.getKey(), e.getValue());
				else plan.advertencias.add("La columna '" + e.getKey() + "' indicada en los tipos no existe en el archivo");
			}
		}

		// ---- 3. Tipo de cada columna (el indicado, o el detectado por sus valores)
		for (int k = 0; k < indices.size(); k++) {
			int col = indices.get(k);
			String tipo = forzados.get(originales.get(col).toLowerCase(Locale.ROOT));
			if (tipo == null) {
				List<Object> valores = new ArrayList<>();
				for (ExcelLector.Fila f : h.filas()) valores.add(f.celdas()[col]);
				tipo = inferir(valores);
				if (mezclaNumerosYTexto(valores)) {
					plan.advertencias.add("La columna '" + nombres.get(k) + "' mezcla números y texto, por eso se guardará como " + tipo
							+ ". Si debe ser numérica, corrige esas celdas en el Excel");
				}
			}
			boolean filtrable = !tipo.equals("texto");   // rangos de números y fechas son lo que más se filtra
			plan.columnas.add(new Columna(col, nombres.get(k), tipo, filtrable));
		}

		// ---- 4. Valores: se validan con las reglas de los registros (tipo, rango, largo)
		List<String> errores = new ArrayList<>();
		int totalErrores = 0;
		Campos[] temporales = new Campos[plan.columnas.size()];
		for (int k = 0; k < temporales.length; k++) {
			temporales[k] = new Campos();
			temporales[k].setNombrecampo(plan.columnas.get(k).nombre());
			temporales[k].setTipocampo(plan.columnas.get(k).tipo());
		}
		int sinCabecera = 0;
		long textoTotal = 0;
		for (ExcelLector.Fila f : h.filas()) {
			Object[] valores = new Object[plan.columnas.size()];
			boolean alguno = false;
			for (int k = 0; k < valores.length; k++) {
				Object crudo = f.celdas()[plan.columnas.get(k).indice()];
				if (crudo == null) continue;
				try {
					Object v = Indexador.normalizar(temporales[k], convertir(crudo, plan.columnas.get(k).tipo()));
					valores[k] = v;
					alguno |= v != null;
					if (v instanceof String texto && (textoTotal += texto.length()) > TEXTO_TOTAL_MAX) {
						throw new ReglaNegocioException("El archivo contiene demasiado texto (máximo " + TEXTO_TOTAL_MAX / 1_000_000 + " millones de caracteres)");
					}
				} catch (ReglaNegocioException e) {
					if (e.getMessage().startsWith("El archivo contiene demasiado texto")) throw e;
					if (++totalErrores <= MAX_ERRORES) errores.add("Fila " + f.numero() + ": " + e.getMessage());
				}
			}
			if (alguno) plan.filas.add(new FilaPlan(f.numero(), valores));
			else if (hayDatosSinCabecera(f, originales)) sinCabecera++;
		}
		if (totalErrores > 0) {
			StringBuilder msg = new StringBuilder("El archivo tiene ").append(totalErrores)
					.append(totalErrores == 1 ? " valor inválido" : " valores inválidos").append(" y no se importó nada:");
			for (String e : errores) msg.append("\n- ").append(e);
			if (totalErrores > MAX_ERRORES) msg.append("\n- ... y ").append(totalErrores - MAX_ERRORES).append(" más");
			throw new ReglaNegocioException(msg.toString());
		}

		if (sinCabecera > 0) plan.advertencias.add(sinCabecera + " fila(s) solo tenían datos en columnas sin cabecera y se omitieron");
		if (h.celdasIgnoradas() > 0) plan.advertencias.add(h.celdasIgnoradas() + " celda(s) fuera de las columnas permitidas se ignoraron");
		if (hayColumnasSinCabecera(h, originales)) plan.advertencias.add("Había columnas con datos pero sin cabecera: se ignoraron");
		return plan;
	}

	// "Precio=decimal;Código=texto" -> {precio: decimal, código: texto}
	static Map<String, String> parsearTipos(String s) {
		Map<String, String> r = new HashMap<>();
		if (s == null || s.isBlank()) return r;
		for (String par : s.split(";")) {
			if (par.isBlank()) continue;
			int i = par.lastIndexOf('=');
			if (i <= 0) throw new ReglaNegocioException("Formato de tipos no válido: usa Columna=tipo;Otra=tipo");
			String nombre = par.substring(0, i).trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
			String tipo = par.substring(i + 1).trim().toLowerCase(Locale.ROOT);
			if (!TIPOS.contains(tipo)) {
				throw new ReglaNegocioException("Tipo no válido para '" + par.substring(0, i).trim() + "': usa texto, numero, decimal o fecha");
			}
			r.put(nombre, tipo);
		}
		return r;
	}

	// ------------------------------------------------------------------------------------------ tipos

	static boolean mezclaNumerosYTexto(List<Object> celdas) {
		boolean numeros = false, textos = false;
		for (Object o : celdas) {
			if (o instanceof BigDecimal) numeros = true;
			else if (o instanceof String) textos = true;
		}
		return numeros && textos;
	}

	static String inferir(List<Object> celdas) {
		int total = 0, numeros = 0, fechas = 0;
		boolean entero = true, enRango = true;
		for (Object o : celdas) {
			if (o == null) continue;
			total++;
			if (o instanceof BigDecimal b) {
				numeros++;
				if (b.scale() > 0) entero = false;
				if (b.abs().compareTo(LIMITE) >= 0) enRango = false;
			} else if (o instanceof LocalDate || o instanceof LocalDateTime) {
				fechas++;
			}
		}
		if (total == 0) return "texto";
		if (numeros == total && enRango) return entero ? "numero" : "decimal";
		if (fechas == total) return "fecha";
		return "texto";   // texto, mezclas, horas y booleanos
	}

	// Lleva el valor del Excel al formato que espera Indexador.normalizar para ese tipo
	static Object convertir(Object o, String tipo) {
		switch (tipo) {
			case "texto":
				return texto(o);
			case "fecha":
				return o instanceof LocalDate || o instanceof LocalDateTime ? o.toString() : o;
			default: // numero, decimal: si no es número, Indexador lo rechaza con un mensaje claro
				return o;
		}
	}

	private static String texto(Object o) {
		if (o instanceof String s) return s;
		if (o instanceof BigDecimal b) return b.toPlainString();
		if (o instanceof Boolean b) return b ? "Sí" : "No";
		if (o instanceof LocalTime t) return t.getSecond() == 0 ? t.toString() : t.withNano(0).toString();
		return o.toString();   // LocalDate, LocalDateTime
	}

	private static boolean hayDatosSinCabecera(ExcelLector.Fila f, Map<Integer, String> conCabecera) {
		for (int i = 0; i < f.celdas().length; i++) if (f.celdas()[i] != null && !conCabecera.containsKey(i)) return true;
		return false;
	}

	private static boolean hayColumnasSinCabecera(ExcelLector.Hoja h, Map<Integer, String> conCabecera) {
		for (ExcelLector.Fila f : h.filas()) if (hayDatosSinCabecera(f, conCabecera)) return true;
		return false;
	}
}
