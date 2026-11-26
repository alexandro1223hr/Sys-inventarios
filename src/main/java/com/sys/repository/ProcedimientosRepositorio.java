package com.sys.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

/**
 * Llamadas a los procedimientos almacenados con CALL nativo.
 * No uses @Procedure ni StoredProcedureQuery: pgjdbc traduce {call ...} a "SELECT función(...)",
 * y PostgreSQL responde "es un procedimiento, use CALL".
 *
 * Los errores de negocio (stock insuficiente, sin permiso, producto inexistente...) llegan como
 * excepción con SQLSTATE P0001; el mensaje está en getMostSpecificCause().getMessage().
 */
@Repository
@RequiredArgsConstructor
public class ProcedimientosRepositorio {

	public record ItemVenta(Integer idproducto, Integer cantidad) {}
	public record ResultadoVenta(Long idventa, BigDecimal total) {}

	private final JdbcTemplate jdbc;

	/** Crea el sistema con sus 4 módulos y campos predefinidos. Devuelve idsistema. */
	public Integer crearSistema(Integer idusuario, String nombrenegocio,
			String colorprincipal, String colorsecundario, String logourl) {
		return jdbc.queryForObject("CALL pa_crear_sistema(?, ?, ?, ?, ?, NULL)", Integer.class,
				idusuario, nombrenegocio, colorprincipal, colorsecundario, logourl);
	}

	/** idpersonal = null cuando vende el administrador. Precio y total los calcula la BD. */
	public ResultadoVenta registrarVenta(Integer idsistema, Integer idpersonal, String cliente, List<ItemVenta> items) {
		// La clave "idProducto" (con P mayúscula) la exige el procedimiento. Ambos valores son Integer: sin riesgo de inyección
		String detalles = items.stream()
				.map(i -> "{\"idProducto\":" + i.idproducto() + ",\"cantidad\":" + i.cantidad() + "}")
				.collect(Collectors.joining(",", "[", "]"));

		return jdbc.queryForObject(
				"CALL pa_registrar_venta_completa(?, CAST(? AS integer), ?, CAST(? AS jsonb), NULL, NULL)",
				(rs, n) -> new ResultadoVenta(rs.getLong(1), rs.getBigDecimal(2)),
				idsistema, idpersonal, cliente, detalles);
	}

	/** tipo: Entrada | Salida | Ajuste. En 'Ajuste', cantidad es el stock resultante (puede ser 0). */
	public void registrarMovimiento(Integer idsistema, Integer idproducto, String tipo,
			Integer cantidad, String motivo, Integer idpersonal) {
		jdbc.update("CALL pa_movimiento_inventario(?, ?, ?, ?, ?, CAST(? AS integer))",
				idsistema, idproducto, tipo, cantidad, motivo, idpersonal);
	}
}