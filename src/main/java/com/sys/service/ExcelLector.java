package com.sys.service;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.sys.exception.ReglaNegocioException;

/**
 * Lector de archivos .xlsx sin dependencias externas: un .xlsx es un zip con XML.
 * Lee en streaming (la hoja nunca se carga completa en memoria) y aborta al pasar los límites.
 * Valores que entrega por celda: String, BigDecimal, LocalDate, LocalDateTime, LocalTime o Boolean (null = vacía).
 * Solo lee la primera hoja visible.
 */
final class ExcelLector {

	private static final String NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
	private static final long MAX_HOJA = 40L * 1024 * 1024;    // bytes ya descomprimidos (defensa contra zip bombs)
	private static final long MAX_TEXTOS = 10L * 1024 * 1024;
	private static final long MAX_PEQUENO = 1L * 1024 * 1024;  // workbook.xml, estilos y relaciones
	private static final int MAX_TEXTO_CELDA = 40_000;           // Excel admite 32.767 caracteres por celda

	/** numero = número de fila en Excel (1 = primera fila). */
	record Fila(int numero, Object[] celdas) {}

	/** cabeceras y celdas van indexadas por columna (0 = A). */
	record Hoja(String nombre, int filaCabecera, Object[] cabeceras, List<Fila> filas, int celdasIgnoradas) {}

	private ExcelLector() {}

	/**
	 * @param filaCabecera fila (1-based) donde están los nombres de columna; 0 = la primera fila con contenido
	 * @param maxFilas     máximo de filas de datos (sin contar la cabecera)
	 * @param maxColumnas  máximo de columnas leídas
	 */
	static Hoja leer(Path archivo, int filaCabecera, int maxFilas, int maxColumnas) {
		verificarFormato(archivo);
		try (ZipFile zip = new ZipFile(archivo.toFile())) {
			if (zip.size() > 5000) throw new ReglaNegocioException("El archivo Excel no es válido");

			ZipEntry libro = zip.getEntry("xl/workbook.xml");
			if (libro == null) throw new ReglaNegocioException("El archivo no es un Excel (.xlsx) válido");

			Libro datosLibro = new Libro();
			parsear(abrir(zip, libro, MAX_PEQUENO), datosLibro);
			Libro.Hoja elegida = datosLibro.elegir();
			if (elegida == null) throw new ReglaNegocioException("El archivo no tiene hojas");

			String ruta = rutaHoja(zip, elegida.rid);
			ZipEntry entradaHoja = zip.getEntry(ruta);
			if (entradaHoja == null) throw new ReglaNegocioException("No se pudo leer la hoja '" + elegida.nombre + "'");

			List<String> textos = new ArrayList<>();
			ZipEntry compartidos = zip.getEntry("xl/sharedStrings.xml");
			if (compartidos != null) parsear(abrir(zip, compartidos, MAX_TEXTOS), new TextosCompartidos(textos));

			Estilos estilos = new Estilos();
			ZipEntry entradaEstilos = zip.getEntry("xl/styles.xml");
			if (entradaEstilos != null) parsear(abrir(zip, entradaEstilos, MAX_PEQUENO), estilos);

			LectorHoja lector = new LectorHoja(textos, estilos.esFecha(), datosLibro.date1904,
					filaCabecera, maxFilas, maxColumnas);
			parsear(abrir(zip, entradaHoja, MAX_HOJA), lector);

			if (lector.cabeceras == null) throw new ReglaNegocioException("La hoja '" + elegida.nombre + "' está vacía");
			return new Hoja(elegida.nombre, lector.filaCabecera, lector.cabeceras, lector.filas, lector.ignoradas);
		} catch (ZipException e) {
			throw new ReglaNegocioException("El archivo no es un Excel (.xlsx) válido");
		} catch (IOException | SAXException | ParserConfigurationException e) {
			ReglaNegocioException regla = buscarRegla(e);
			if (regla != null) throw regla;
			throw new ReglaNegocioException("No se pudo leer el archivo Excel. Comprueba que sea un .xlsx válido");
		}
	}

	// ---------------------------------------------------------------------------------- formato

	private static void verificarFormato(Path archivo) {
		byte[] b = new byte[4];
		try (InputStream in = Files.newInputStream(archivo)) {
			if (in.readNBytes(b, 0, 4) < 4) throw new ReglaNegocioException("El archivo está vacío o no es un Excel válido");
		} catch (IOException e) {
			throw new ReglaNegocioException("No se pudo leer el archivo");
		}
		if (b[0] == 'P' && b[1] == 'K') return; // zip: .xlsx
		if ((b[0] & 0xFF) == 0xD0 && (b[1] & 0xFF) == 0xCF && (b[2] & 0xFF) == 0x11 && (b[3] & 0xFF) == 0xE0) {
			throw new ReglaNegocioException("Los archivos .xls (Excel antiguo) no se admiten: guárdalo como .xlsx y vuelve a subirlo");
		}
		throw new ReglaNegocioException("El archivo no es un Excel (.xlsx) válido");
	}

	private static ReglaNegocioException buscarRegla(Throwable e) {
		for (Throwable t = e; t != null; t = t.getCause()) {
			if (t instanceof ReglaNegocioException r) return r;
			if (t.getCause() == t) break;
		}
		return null;
	}

	// ---------------------------------------------------------------------------------- XML seguro

	private static void parsear(InputStream in, DefaultHandler h) throws IOException, SAXException, ParserConfigurationException {
		try (in) {
			SAXParserFactory f = SAXParserFactory.newInstance();
			f.setNamespaceAware(true);
			f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // sin DTD: sin XXE ni "billion laughs"
			opcional(f, XMLConstants.FEATURE_SECURE_PROCESSING, true);
			opcional(f, "http://xml.org/sax/features/external-general-entities", false);
			opcional(f, "http://xml.org/sax/features/external-parameter-entities", false);
			f.newSAXParser().parse(in, h);
		}
	}

	private static void opcional(SAXParserFactory f, String caracteristica, boolean valor) {
		try { f.setFeature(caracteristica, valor); } catch (Exception ignorada) { /* el analizador no la soporta */ }
	}

	// Entrada del zip protegida: ver Seguro
	private static InputStream abrir(ZipFile zip, ZipEntry entrada, long tope) throws IOException {
		return new Seguro(zip.getInputStream(entrada), tope);
	}

	/**
	 * Filtro de bytes que protege al analizador XML ANTES de que reciba el contenido. Un .xlsx legítimo no necesita
	 * nada de lo que se rechaza aquí, y el analizador acumula en memoria cada comentario o etiqueta completa:
	 *  - tope de bytes descomprimidos (zip bombs);
	 *  - sin comentarios ni instrucciones de procesamiento (salvo la declaración XML inicial);
	 *  - etiquetas de hasta 64 KB (atributos gigantes);
	 *  - codificación UTF-8 obligatoria (impide esconder lo anterior en UTF-16).
	 */
	private static final class Seguro extends FilterInputStream {
		private static final int MAX_ETIQUETA = 64 * 1024;
		private static final Pattern CODIFICACION = Pattern.compile("encoding\\s*=\\s*[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);

		private final long tope;
		private final byte[] uno = new byte[1];
		private final byte[] cabecera = new byte[256];
		private int largoCabecera;
		private boolean cabeceraValidada;
		private long leidos;
		private int estado;                 // 0 normal | 1 tras '<' | 2 tras '<!' | 3 tras '<!-'
		private int largoEtiqueta = -1;     // -1 = fuera de etiqueta
		private long inicioEtiqueta;

		Seguro(InputStream in, long tope) { super(in); this.tope = tope; }

		@Override public int read() throws IOException {
			int n = read(uno, 0, 1);
			return n < 0 ? -1 : (uno[0] & 0xFF);
		}

		@Override public int read(byte[] buf, int off, int len) throws IOException {
			int n = super.read(buf, off, len);
			if (n > 0) examinar(buf, off, n);
			else if (n < 0 && !cabeceraValidada) validarCabecera();
			return n;
		}

		private void examinar(byte[] b, int off, int n) {
			long base = leidos;
			if ((leidos += n) > tope) throw new ReglaNegocioException("El archivo es demasiado grande una vez descomprimido");
			for (int i = off; i < off + n; i++) {
				byte c = b[i];
				if (largoCabecera < cabecera.length) cabecera[largoCabecera++] = c;

				if (c == '<') { largoEtiqueta = 0; inicioEtiqueta = base + (i - off); }
				else if (c == '>') largoEtiqueta = -1;
				else if (largoEtiqueta >= 0 && ++largoEtiqueta > MAX_ETIQUETA) throw invalido();

				switch (estado) {
					case 0 -> { if (c == '<') estado = 1; }
					case 1 -> {
						if (c == '!') estado = 2;
						else if (c == '?') { if (inicioEtiqueta > 3) throw invalido(); estado = 0; } // solo la declaración inicial
						else estado = c == '<' ? 1 : 0;
					}
					case 2 -> estado = c == '-' ? 3 : (c == '<' ? 1 : 0);   // <!DOCTYPE lo rechaza el analizador; <![CDATA[ llega por partes
					default -> { if (c == '-') throw invalido(); estado = c == '<' ? 1 : 0; }  // "<!--" = comentario
				}
			}
			if (!cabeceraValidada && largoCabecera == cabecera.length) validarCabecera();
		}

		private void validarCabecera() {
			cabeceraValidada = true;
			String s = new String(cabecera, 0, largoCabecera, StandardCharsets.ISO_8859_1);
			int i = s.startsWith("\u00EF\u00BB\u00BF") ? 3 : 0;               // BOM de UTF-8
			if (i >= s.length() || s.charAt(i) != '<' || s.indexOf('\0') >= 0) throw invalido();   // UTF-16/32 u otro
			if (s.startsWith("<?xml", i)) {
				int fin = s.indexOf("?>", i);
				Matcher m = CODIFICACION.matcher(fin < 0 ? s.substring(i) : s.substring(i, fin));
				if (m.find() && !m.group(1).equalsIgnoreCase("UTF-8")) throw invalido();
			}
		}

		private static ReglaNegocioException invalido() { return new ReglaNegocioException("El archivo Excel no es válido"); }
	}

	// Ruta de la hoja dentro del zip, según las relaciones del libro
	private static String rutaHoja(ZipFile zip, String rid) throws IOException, SAXException, ParserConfigurationException {
		ZipEntry rels = zip.getEntry("xl/_rels/workbook.xml.rels");
		if (rels != null && rid != null) {
			Map<String, String> destinos = new HashMap<>();
			parsear(abrir(zip, rels, MAX_PEQUENO), new DefaultHandler() {
				@Override public void startElement(String uri, String local, String qn, Attributes a) {
					if ("Relationship".equals(local)) destinos.put(a.getValue("Id"), a.getValue("Target"));
				}
			});
			String destino = destinos.get(rid);
			if (destino != null) return destino.startsWith("/") ? destino.substring(1) : "xl/" + destino;
		}
		return "xl/worksheets/sheet1.xml";
	}

	// ---------------------------------------------------------------------------------- workbook.xml

	private static final class Libro extends DefaultHandler {
		static final class Hoja { String nombre; String rid; boolean oculta; }
		final List<Hoja> hojas = new ArrayList<>();
		boolean date1904;

		@Override public void startElement(String uri, String local, String qn, Attributes a) {
			if ("workbookPr".equals(local)) {
				String v = a.getValue("date1904");
				date1904 = "1".equals(v) || "true".equalsIgnoreCase(v);
			} else if ("sheet".equals(local)) {
				Hoja h = new Hoja();
				h.nombre = a.getValue("name");
				h.rid = a.getValue(NS_REL, "id");
				if (h.rid == null) h.rid = a.getValue("r:id");
				String estado = a.getValue("state");
				h.oculta = "hidden".equals(estado) || "veryHidden".equals(estado);
				hojas.add(h);
			}
		}

		Hoja elegir() {
			for (Hoja h : hojas) if (!h.oculta) return h;
			return hojas.isEmpty() ? null : hojas.get(0);
		}
	}

	// ---------------------------------------------------------------------------------- sharedStrings.xml

	private static final class TextosCompartidos extends DefaultHandler {
		private final List<String> textos;
		private final StringBuilder actual = new StringBuilder();
		private boolean enT, enFonetico;

		TextosCompartidos(List<String> textos) { this.textos = textos; }

		@Override public void startElement(String uri, String local, String qn, Attributes a) {
			switch (local) {
				case "si" -> actual.setLength(0);
				case "rPh" -> enFonetico = true;           // lectura fonética (japonés): no es parte del texto
				case "t" -> enT = !enFonetico;
				default -> { }
			}
		}
		@Override public void characters(char[] c, int s, int l) {
			if (!enT) return;
			if (actual.length() + l > MAX_TEXTO_CELDA) throw new ReglaNegocioException("Una celda tiene demasiado texto (máximo 32.767 caracteres)");
			actual.append(c, s, l);
		}
		@Override public void endElement(String uri, String local, String qn) {
			switch (local) {
				case "t" -> enT = false;
				case "rPh" -> enFonetico = false;
				case "si" -> textos.add(actual.toString());
				default -> { }
			}
		}
	}

	// ---------------------------------------------------------------------------------- styles.xml

	// Qué estilos de celda (cellXfs) son formatos de fecha: se necesita para distinguir fechas de números
	private static final class Estilos extends DefaultHandler {
		private final Map<Integer, String> formatos = new HashMap<>();
		private final List<Integer> idsPorEstilo = new ArrayList<>();
		private boolean enCellXfs;

		@Override public void startElement(String uri, String local, String qn, Attributes a) {
			switch (local) {
				case "numFmt" -> {
					try { formatos.put(Integer.parseInt(a.getValue("numFmtId")), a.getValue("formatCode")); }
					catch (NumberFormatException ignorada) { }
				}
				case "cellXfs" -> enCellXfs = true;
				case "xf" -> {
					if (!enCellXfs) return;
					int id = 0;
					try { id = Integer.parseInt(a.getValue("numFmtId")); } catch (NumberFormatException ignorada) { }
					idsPorEstilo.add(id);
				}
				default -> { }
			}
		}
		@Override public void endElement(String uri, String local, String qn) {
			if ("cellXfs".equals(local)) enCellXfs = false;
		}

		boolean[] esFecha() {
			boolean[] r = new boolean[idsPorEstilo.size()];
			for (int i = 0; i < r.length; i++) r[i] = formatoFecha(idsPorEstilo.get(i), formatos.get(idsPorEstilo.get(i)));
			return r;
		}

		static boolean formatoFecha(int id, String codigo) {
			if (codigo == null) {
				return (id >= 14 && id <= 22) || (id >= 27 && id <= 36) || (id >= 45 && id <= 47) || (id >= 50 && id <= 58);
			}
			// Se quitan literales "...", caracteres escapados, y [colores/condiciones/idioma]; se conservan [h] [m] [s]
			String f = codigo.replaceAll("\"[^\"]*\"", "")
					.replaceAll("\\\\.", "")
					.replaceAll("_.", "")
					.replaceAll("\\[(?![hHmMsS]+\\])[^\\]]*\\]", "");
			return f.matches("(?is).*[ymdhs].*");
		}
	}

	// ---------------------------------------------------------------------------------- hoja

	private static final class LectorHoja extends DefaultHandler {
		private final List<String> textos;
		private final boolean[] esFecha;
		private final boolean date1904;
		private final int filaCabeceraPedida, maxFilas, maxColumnas;

		Object[] cabeceras;
		int filaCabecera;
		final List<Fila> filas = new ArrayList<>();
		int ignoradas, ignoradasFila;

		private int filaActual, ultimaFila, columnaActual;
		private Object[] celdas;
		private boolean hayDatos;
		private String tipo;
		private int estilo;
		private final StringBuilder texto = new StringBuilder();
		private boolean enV, enT, enFonetico, hayV;

		LectorHoja(List<String> textos, boolean[] esFecha, boolean date1904, int filaCabecera, int maxFilas, int maxColumnas) {
			this.textos = textos; this.esFecha = esFecha; this.date1904 = date1904;
			this.filaCabeceraPedida = filaCabecera; this.maxFilas = maxFilas; this.maxColumnas = maxColumnas;
		}

		@Override public void startElement(String uri, String local, String qn, Attributes a) {
			switch (local) {
				case "row" -> {
					String r = a.getValue("r");
					filaActual = r != null ? parseEntero(r, ultimaFila + 1) : ultimaFila + 1;
					ultimaFila = filaActual;
					celdas = new Object[maxColumnas];
					hayDatos = false;
					ignoradasFila = 0;
					columnaActual = -1;
				}
				case "c" -> {
					int col = columna(a.getValue("r"));
					columnaActual = col >= 0 ? col : columnaActual + 1;
					tipo = a.getValue("t");
					estilo = parseEntero(a.getValue("s"), 0);
					texto.setLength(0);
					hayV = false;
				}
				case "v" -> { enV = true; hayV = true; }
				case "is" -> hayV = true;
				case "rPh" -> enFonetico = true;
				case "t" -> enT = !enFonetico;
				default -> { }
			}
		}

		@Override public void characters(char[] c, int s, int l) {
			if (!enV && !enT) return;
			if (texto.length() + l > MAX_TEXTO_CELDA) throw new ReglaNegocioException("Una celda tiene demasiado texto (máximo 32.767 caracteres)");
			texto.append(c, s, l);
		}

		@Override public void endElement(String uri, String local, String qn) {
			switch (local) {
				case "v" -> enV = false;
				case "t" -> enT = false;
				case "rPh" -> enFonetico = false;
				case "c" -> terminarCelda();
				case "row" -> terminarFila();
				default -> { }
			}
		}

		private void terminarCelda() {
			if (celdas == null || !hayV) return;
			Object v = valor();
			if (v == null) return;
			if (columnaActual >= maxColumnas) { ignoradas++; ignoradasFila++; return; }
			celdas[columnaActual] = v;
			hayDatos = true;
		}

		private void terminarFila() {
			Object[] fila = celdas;
			celdas = null;
			if (!hayDatos) return;
			if (filaCabeceraPedida > 0 && filaActual < filaCabeceraPedida) return; // filas de título antes de la cabecera

			if (cabeceras == null) {
				if (ignoradasFila > 0) throw new ReglaNegocioException("La fila de cabeceras tiene más de " + maxColumnas + " columnas");
				cabeceras = fila;
				filaCabecera = filaActual;
				return;
			}
			filas.add(new Fila(filaActual, fila));
			if (filas.size() > maxFilas) {
				throw new ReglaNegocioException("El archivo tiene más de " + maxFilas + " filas de datos. Divídelo en partes más pequeñas");
			}
		}

		// ---- valor de la celda actual
		private Object valor() {
			String t = texto.toString();
			String tp = tipo == null ? "n" : tipo;
			switch (tp) {
				case "s" -> {
					int i = parseEntero(t.trim(), -1);
					if (i < 0 || i >= textos.size()) return null;
					return texto(textos.get(i));
				}
				case "str", "inlineStr" -> { return texto(t); }
				case "b" -> { return t.trim().equals("1") ? Boolean.TRUE : (t.trim().equals("0") ? Boolean.FALSE : null); }
				case "e" -> { return null; }              // #N/A, #REF!, ...: se trata como vacía
				case "d" -> { return fechaIso(t.trim()); }
				default -> { return numero(t.trim()); }
			}
		}

		private static String texto(String s) { return s == null || s.isBlank() ? null : s; }

		private static Object fechaIso(String s) {
			try { return s.length() <= 10 ? LocalDate.parse(s) : LocalDateTime.parse(s.endsWith("Z") ? s.substring(0, s.length() - 1) : s); }
			catch (DateTimeParseException e) { return s.isEmpty() ? null : s; }
		}

		private Object numero(String s) {
			if (s.isEmpty()) return null;
			BigDecimal n;
			try { n = new BigDecimal(s); } catch (NumberFormatException e) { return null; }
			if (estilo >= 0 && estilo < esFecha.length && esFecha[estilo]) {
				Object f = fecha(n);
				if (f != null) return f;
			}
			// Excel guarda 15-17 dígitos: 2.9999999999999996 debe volver a ser 3
			return n.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
		}

		// Número de serie de Excel -> fecha, fecha y hora, o solo hora
		private Object fecha(BigDecimal n) {
			double serie = n.doubleValue();
			if (serie < 0 || serie >= 2958466) return null;                // fuera del rango de fechas de Excel
			if (serie < 1 && !(date1904 && serie == 0)) return LocalTime.ofSecondOfDay(Math.min(86399, Math.round(serie * 86400d)));
			long seg = Math.round(serie * 86400d);
			long dias = Math.floorDiv(seg, 86400L);
			int delDia = (int) Math.floorMod(seg, 86400L);
			LocalDate base = date1904 ? LocalDate.of(1904, 1, 1) : (dias < 61 ? LocalDate.of(1899, 12, 31) : LocalDate.of(1899, 12, 30));
			LocalDate dia = base.plusDays(dias);
			return delDia == 0 ? dia : LocalDateTime.of(dia, LocalTime.ofSecondOfDay(delDia));
		}

		private static int parseEntero(String s, int porDefecto) {
			if (s == null) return porDefecto;
			try { return Integer.parseInt(s); } catch (NumberFormatException e) { return porDefecto; }
		}

		// "B12" -> 1 ; "AA3" -> 26 ; sin referencia -> -1
		private static int columna(String ref) {
			if (ref == null) return -1;
			int idx = 0, i = 0;
			for (; i < ref.length(); i++) {
				char ch = ref.charAt(i);
				if (ch < 'A' || ch > 'Z') break;
				idx = idx * 26 + (ch - 'A' + 1);
			}
			return i == 0 ? -1 : idx - 1;
		}
	}
}
