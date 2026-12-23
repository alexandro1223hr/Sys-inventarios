package com.sys.service;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.sys.exception.NoEncontradoException;
import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.CamposInterfaz;
import com.sys.interfaces.ImportacionInterfaz;
import com.sys.model.Campos;
import com.sys.model.Modulos;
import com.sys.model.Registrosindice;
import com.sys.repository.CamposRepositorio;
import com.sys.repository.ModulosRepositorio;
import com.sys.repository.RegistrosRepositorio;

/**
 * Flujo: 1) se lee y valida TODO el archivo en memoria, sin tocar la base de datos; 2) en una sola transacción
 * corta se crean los campos y se insertan los registros en lotes JDBC.
 * No es @Transactional a propósito: leer el archivo no debe retener una conexión de la base de datos.
 * Las inserciones son masivas (no una por fila) porque con una base remota cada ida y vuelta cuesta milisegundos.
 */
@Service
public class ImportacionServicio implements ImportacionInterfaz {

	private static final long MAX_BYTES = 5L * 1024 * 1024;
	private static final int LOTE = 1000;
	private static final int FILAS_MUESTRA = 5;

	// Reserva los ids de golpe: así se pueden insertar registro e índice en lotes sin leer ids generados
	static final String SQL_IDS = "SELECT nextval(pg_get_serial_sequence('registros', 'idregistro')) FROM generate_series(1, ?)";
	static final String SQL_REGISTRO = "INSERT INTO registros (idregistro, idsistema, idmodulo, datos, eliminado, fechacreacion, fechaactualizacion) OVERRIDING SYSTEM VALUE VALUES (?, ?, ?, CAST(? AS jsonb), false, now(), now())";;
	static final String SQL_INDICE = "INSERT INTO registrosindice (idregistro, idcampo, idmodulo, valortexto, valornumero, valorfecha) VALUES (?, ?, ?, ?, ?, ?)";
	static final String SQL_BLOQUEO = "SELECT idmodulo FROM modulos WHERE idmodulo = ? AND idsistema = ? FOR UPDATE";

	@Autowired ModulosRepositorio mr;
	@Autowired CamposRepositorio cr;
	@Autowired RegistrosRepositorio rr;
	@Autowired CamposInterfaz ci;
	@Autowired JdbcTemplate jdbc;
	@Autowired TransactionTemplate tx;

	@Value("${importacion.max-filas:5000}") int maxFilas;
	@Value("${importacion.max-columnas:30}") int maxColumnas;

	@Override
	public Disponibilidad disponibilidad(int idmodulo, int idsistema) {
		String motivo = motivoNoDisponible(idmodulo, idsistema);
		return new Disponibilidad(motivo == null, motivo);
	}

	@Override
	public Resultado importar(int idmodulo, int idsistema, MultipartFile archivo, Integer filaCabecera, String tipos, boolean soloVista) {
		String motivo = motivoNoDisponible(idmodulo, idsistema); // falla rápido, antes de leer el archivo
		if (motivo != null) throw new ReglaNegocioException(motivo);
		if (filaCabecera != null && filaCabecera < 1) throw new ReglaNegocioException("La fila de cabeceras debe ser 1 o mayor");

		ImportacionPlan plan = planificar(archivo, filaCabecera == null ? 0 : filaCabecera, ImportacionPlan.parsearTipos(tipos));
		if (soloVista) return resultado(plan, false);

		tx.execute(status -> {
			escribir(idmodulo, idsistema, plan);
			return null;
		});
		return resultado(plan, true);
	}

	// ---------------------------------------------------------------------------- reglas

	// null = se puede importar
	private String motivoNoDisponible(int idmodulo, int idsistema) {
		Modulos m = mr.buscar(idmodulo, idsistema).orElse(null);
		if (m == null) throw new NoEncontradoException("El módulo no existe");
		if (m.getPredefinido() != null) return "Solo se puede importar en módulos personalizados";
		if (!cr.listar(idmodulo, idsistema).isEmpty()) return "El módulo ya tiene campos: solo se puede importar en un módulo nuevo";
		if (!rr.lote(idmodulo, 0L, PageRequest.of(0, 1)).isEmpty()) return "El módulo ya tiene registros: solo se puede importar en un módulo nuevo";
		return null;
	}

	// ---------------------------------------------------------------------------- lectura (sin base de datos)

	private ImportacionPlan planificar(MultipartFile archivo, int filaCabecera, Map<String, String> tipos) {
		if (archivo == null || archivo.isEmpty()) throw new ReglaNegocioException("Falta el archivo Excel");
		if (archivo.getSize() > MAX_BYTES) throw new ReglaNegocioException("El archivo supera el tamaño máximo de 5 MB");

		Path temporal = null;
		try {
			temporal = Files.createTempFile("importacion-", ".xlsx"); // el lector trabaja sobre disco, no sobre memoria
			try (InputStream in = archivo.getInputStream()) {
				Files.copy(in, temporal, StandardCopyOption.REPLACE_EXISTING);
			}
			return ImportacionPlan.crear(ExcelLector.leer(temporal, filaCabecera, maxFilas, maxColumnas), tipos);
		} catch (IOException e) {
			throw new ReglaNegocioException("No se pudo leer el archivo");
		} finally {
			if (temporal != null) {
				try { Files.deleteIfExists(temporal); } catch (IOException ignorada) { /* se limpia solo */ }
			}
		}
	}

	// ---------------------------------------------------------------------------- escritura (dentro de la transacción)

	private void escribir(int idmodulo, int idsistema, ImportacionPlan plan) {
		// Bloquea el módulo: dos importaciones simultáneas no pueden pasar a la vez la verificación de "módulo vacío"
		if (jdbc.queryForList(SQL_BLOQUEO, Integer.class, idmodulo, idsistema).isEmpty()) {
			throw new NoEncontradoException("El módulo no existe");
		}
		String motivo = motivoNoDisponible(idmodulo, idsistema);
		if (motivo != null) throw new ReglaNegocioException(motivo);

		// Campos: con las mismas reglas que al crearlos a mano (nombre único, tipo, orden)
		Campos[] campos = new Campos[plan.columnas.size()];
		for (int k = 0; k < campos.length; k++) {
			ImportacionPlan.Columna col = plan.columnas.get(k);
			Campos c = new Campos();
			c.setNombrecampo(col.nombre());
			c.setTipocampo(col.tipo());
			c.setFiltrable(col.filtrable());
			campos[k] = ci.crear(idsistema, idmodulo, c);
		}
		if (plan.filas.isEmpty()) return;

		// Registros e índice
		int n = plan.filas.size();
		List<Long> ids = jdbc.queryForList(SQL_IDS, Long.class, n);
		List<Object[]> registros = new ArrayList<>(n);
		List<Object[]> indice = new ArrayList<>();
		Registrosindice conversor = new Registrosindice(); // solo para reutilizar Indexador.aplicar (misma conversión que al guardar a mano)

		for (int r = 0; r < n; r++) {
			Object[] valores = plan.filas.get(r).valores();
			Long id = ids.get(r);
			Map<String, Object> datos = new LinkedHashMap<>();
			for (int k = 0; k < campos.length; k++) {
				Object v = valores[k];
				if (v == null) continue;
				datos.put(String.valueOf(campos[k].getIdcampo()), v);
				if (campos[k].isFiltrable()) {
					Indexador.aplicar(conversor, campos[k], v);
					indice.add(new Object[] { id, campos[k].getIdcampo(), idmodulo,
							conversor.getValortexto(), conversor.getValornumero(), conversor.getValorfecha() });
				}
			}
			registros.add(new Object[] { id, idsistema, idmodulo, JsonDatos.aTexto(datos) });
		}

		jdbc.batchUpdate(SQL_REGISTRO, registros, LOTE, (ps, a) -> {
			ps.setLong(1, (Long) a[0]);
			ps.setInt(2, (Integer) a[1]);
			ps.setInt(3, (Integer) a[2]);
			ps.setString(4, (String) a[3]);
		});
		jdbc.batchUpdate(SQL_INDICE, indice, LOTE, (ps, a) -> {
			ps.setLong(1, (Long) a[0]);
			ps.setInt(2, (Integer) a[1]);
			ps.setInt(3, (Integer) a[2]);
			if (a[3] != null) ps.setString(4, (String) a[3]); else ps.setNull(4, Types.VARCHAR);
			if (a[4] != null) ps.setBigDecimal(5, (BigDecimal) a[4]); else ps.setNull(5, Types.NUMERIC);
			if (a[5] != null) ps.setObject(6, a[5]); else ps.setNull(6, Types.TIMESTAMP);   // LocalDateTime -> timestamp
		});
	}

	// ---------------------------------------------------------------------------- respuesta

	private Resultado resultado(ImportacionPlan plan, boolean importado) {
		List<Columna> columnas = new ArrayList<>();
		for (ImportacionPlan.Columna c : plan.columnas) columnas.add(new Columna(c.nombre(), c.tipo(), c.filtrable()));

		List<List<String>> muestra = new ArrayList<>();
		for (int i = 0; i < Math.min(FILAS_MUESTRA, plan.filas.size()); i++) {
			List<String> fila = new ArrayList<>();
			for (Object v : plan.filas.get(i).valores()) fila.add(v == null ? "" : (v instanceof BigDecimal b ? b.stripTrailingZeros().toPlainString() : v.toString()));
			muestra.add(fila);
		}
		return new Resultado(importado, plan.hoja, plan.filaCabecera, columnas, plan.filas.size(), plan.advertencias, muestra);
	}
}
