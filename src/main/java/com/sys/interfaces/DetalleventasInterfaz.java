package com.sys.interfaces;

import java.util.List;

import com.sys.model.Detalleventas;

public interface DetalleventasInterfaz {
	List<Detalleventas> listar(long idventa, int idsistema);    // líneas de una venta, con su producto
}
