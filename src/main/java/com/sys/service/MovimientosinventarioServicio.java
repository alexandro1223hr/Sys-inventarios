package com.sys.service;

import java.time.LocalDate;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.MovimientosinventarioInterfaz;
import com.sys.model.Movimientosinventario;
import com.sys.repository.MovimientosinventarioRepositorio;
import com.sys.repository.ProcedimientosRepositorio;

@Service
public class MovimientosinventarioServicio implements MovimientosinventarioInterfaz {

	@Autowired MovimientosinventarioRepositorio mr;
	@Autowired ProcedimientosRepositorio proc;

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
		try {
			proc.registrarMovimiento(idsistema, idproducto, t, cantidad, m, idpersonal);
		} catch (RuntimeException e) {
			throw ReglaNegocioException.traducir(e); // stock insuficiente, producto inexistente...
		}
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
