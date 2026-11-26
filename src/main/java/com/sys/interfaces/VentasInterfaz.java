package com.sys.interfaces;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sys.model.Ventas;
import com.sys.repository.ProcedimientosRepositorio.ItemVenta;
import com.sys.repository.ProcedimientosRepositorio.ResultadoVenta;

// Las ventas no se editan ni se eliminan
public interface VentasInterfaz {
	Page<Ventas> listar(int idsistema, LocalDate desde, LocalDate hasta, Pageable pageable);
	Ventas buscar(long idventa, int idsistema);     // null si no existe
	// idpersonal null = vende el administrador. Precio y total los calcula la BD (pa_registrar_venta_completa)
	ResultadoVenta registrar(int idsistema, Integer idpersonal, String cliente, List<ItemVenta> items);
}
