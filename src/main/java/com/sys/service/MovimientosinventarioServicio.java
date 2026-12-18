package com.sys.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.alertas.AlertasStockServicio;
import com.sys.alertas.StockCambiadoEvento;
import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.MovimientosinventarioInterfaz;
import com.sys.model.Movimientosinventario;
import com.sys.repository.MovimientosinventarioRepositorio;
import com.sys.repository.ProcedimientosRepositorio;
import com.sys.repository.ProductosRepositorio;

@Service
public class MovimientosinventarioServicio implements MovimientosinventarioInterfaz {

	@Autowired MovimientosinventarioRepositorio mr;
	@Autowired ProcedimientosRepositorio proc;
	@Autowired ProductosRepositorio pr;
	@Autowired ApplicationEventPublisher eventos;

	@Override
	@Transactional(readOnly = true)
	public Page<Movimientosinventario> listar(int idsistema, LocalDate desde, LocalDate hasta, Pageable pageable) {
		if (desde == null || hasta == null || desde.isAfter(hasta)) throw new ReglaNegocioException("El rango de fechas no es válido");
		return mr.listar(idsistema, desde, hasta, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Movimientosinventario> porProducto(int idproducto, int idsistema, Pageable pageable) {
		return mr.porProducto(idproducto, idsistema, pageable);
	}

	@Override
	@Transactional
	public void registrar(int idsistema, int idproducto, String tipo, int cantidad, String motivo, Integer idpersonal) {
		String t = tipoValido(tipo);
		if (cantidad < 0 || (!t.equals("Ajuste") && cantidad == 0)) {
			throw new ReglaNegocioException(t.equals("Ajuste")
					? "El stock resultante no puede ser negativo"
					: "La cantidad debe ser mayor que cero");
		}
		String m = Reglas.texto(motivo, "El motivo", 100);
		// Stock antes del movimiento: después se avisa por correo si llegó a su mínimo
		Map<Integer, Integer> antes = AlertasStockServicio.aMapa(pr.stocks(idsistema, List.of(idproducto)));
		try {
			proc.registrarMovimiento(idsistema, idproducto, t, cantidad, m, idpersonal);
		} catch (RuntimeException e) {
			throw ReglaNegocioException.traducir(e); // stock insuficiente, producto inexistente...
		}
		eventos.publishEvent(new StockCambiadoEvento(idsistema, antes));
	}

	// La BD distingue mayúsculas ('Entrada'); aquí se acepta 'entrada', 'ENTRADA', etc.
	private String tipoValido(String tipo) {
		if (tipo != null) {
			switch (tipo.trim().toLowerCase(Locale.ROOT)) {
				case "entrada": return "Entrada";
				case "salida": return "Salida";
				case "ajuste": return "Ajuste";
				default: break;
			}
		}
		throw new ReglaNegocioException("El tipo debe ser Entrada, Salida o Ajuste");
	}
}
