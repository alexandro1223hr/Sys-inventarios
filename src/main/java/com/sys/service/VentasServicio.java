package com.sys.service;

import java.time.LocalDate;
import java.util.List;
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
import com.sys.interfaces.VentasInterfaz;
import com.sys.model.Ventas;
import com.sys.repository.ProcedimientosRepositorio;
import com.sys.repository.ProductosRepositorio;
import com.sys.repository.ProcedimientosRepositorio.ItemVenta;
import com.sys.repository.ProcedimientosRepositorio.ResultadoVenta;
import com.sys.repository.VentasRepositorio;

@Service
public class VentasServicio implements VentasInterfaz {

	@Autowired VentasRepositorio vr;
	@Autowired ProcedimientosRepositorio proc;
	@Autowired ProductosRepositorio pr;
	@Autowired ApplicationEventPublisher eventos;

	@Override
	@Transactional(readOnly = true)
	public Page<Ventas> listar(int idsistema, LocalDate desde, LocalDate hasta, Pageable pageable) {
		if (desde == null || hasta == null || desde.isAfter(hasta)) throw new ReglaNegocioException("El rango de fechas no es válido");
		return vr.listar(idsistema, desde, hasta, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Ventas buscar(long idventa, int idsistema) {
		return vr.buscar(idventa, idsistema).orElse(null);
	}

	@Override
	@Transactional
	public ResultadoVenta registrar(int idsistema, Integer idpersonal, String cliente, List<ItemVenta> items) {
		if (items == null || items.isEmpty()) throw new ReglaNegocioException("La venta debe contener al menos un producto");
		for (ItemVenta i : items) {
			if (i == null || i.idproducto() == null || i.idproducto() <= 0 || i.cantidad() == null || i.cantidad() <= 0) {
				throw new ReglaNegocioException("Cada producto necesita su id y una cantidad mayor que cero");
			}
		}
		String c = Reglas.opcional(cliente, "El cliente", 100);
		// Stock antes de vender: después se avisa por correo si algún producto llegó a su mínimo
		Map<Integer, Integer> antes = AlertasStockServicio.aMapa(
				pr.stocks(idsistema, items.stream().map(ItemVenta::idproducto).distinct().toList()));
		ResultadoVenta r;
		try {
			// Precio y total los calcula la BD; valida stock y permisos del empleado
			r = proc.registrarVenta(idsistema, idpersonal, c, items);
		} catch (RuntimeException e) {
			throw ReglaNegocioException.traducir(e);
		}
		eventos.publishEvent(new StockCambiadoEvento(idsistema, antes));
		return r;
	}
}
