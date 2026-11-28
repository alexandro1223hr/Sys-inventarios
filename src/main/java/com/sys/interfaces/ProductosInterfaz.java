package com.sys.interfaces;

import org.springframework.web.multipart.MultipartFile;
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

	// Sube la imagen, guarda su URL y borra la anterior de Cloudinary. Todo en un solo paso
	Productos cambiarImagen(int idproducto, int idsistema, MultipartFile imagen);
	Productos quitarImagen(int idproducto, int idsistema);          // borra la imagen y deja la URL en null
}
