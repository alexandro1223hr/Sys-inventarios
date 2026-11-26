package com.sys.interfaces;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sys.model.Productos;

public interface ProductosInterfaz {
	Page<Productos> listar(int idsistema, Pageable pageable);
	Productos buscar(int idproducto, int idsistema);                // null si no existe
	List<Productos> stockBajo(int idsistema);
	Productos guardar(int idsistema, Productos p);                  // crea (idproducto null) o edita; nunca modifica el stock
	Productos crearConStock(int idsistema, Productos p, int stockinicial, Integer idpersonal);  // guarda y registra la Entrada inicial
	void eliminar(int idproducto, int idsistema);                   // borrado lógico
}
