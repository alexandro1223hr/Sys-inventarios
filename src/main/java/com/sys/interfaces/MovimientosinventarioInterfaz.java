package com.sys.interfaces;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sys.model.Movimientosinventario;

// Los movimientos no se editan ni se eliminan
public interface MovimientosinventarioInterfaz {
	Page<Movimientosinventario> listar(int idsistema, LocalDate desde, LocalDate hasta, Pageable pageable);
	Page<Movimientosinventario> porProducto(int idproducto, int idsistema, Pageable pageable);     // kardex
	// tipo: Entrada | Salida | Ajuste. En 'Ajuste', cantidad es el stock resultante (puede ser 0). idpersonal null = administrador
	void registrar(int idsistema, int idproducto, String tipo, int cantidad, String motivo, Integer idpersonal);
}
