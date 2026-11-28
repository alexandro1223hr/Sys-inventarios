package com.sys.repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Productos;

// Usa PageRequest.of(pagina, tamaño) SIN Sort: el orden ya viene en la consulta (coincide con ix_productos_sistema)
public interface ProductosRepositorio extends CrudRepository<Productos, Integer> {

	@Query("SELECT p FROM Productos p WHERE p.sistema.idsistema = :idsistema AND p.eliminado = false ORDER BY p.nombreproducto, p.idproducto")
	Page<Productos> listar(@Param("idsistema") Integer idsistema, Pageable pageable);

	@Query("SELECT p FROM Productos p WHERE p.idproducto = :idproducto AND p.sistema.idsistema = :idsistema AND p.eliminado = false")
	Optional<Productos> buscar(@Param("idproducto") Integer idproducto, @Param("idsistema") Integer idsistema);

	// Alerta de reposición
	@Query("SELECT p FROM Productos p WHERE p.sistema.idsistema = :idsistema AND p.eliminado = false AND p.stock <= p.stockminimo ORDER BY p.nombreproducto")
	List<Productos> stockBajo(@Param("idsistema") Integer idsistema);

	// Solo cambia la URL de la imagen. Devuelve 0 si el producto no existe en ese sistema
	@Transactional
	@Modifying
	@Query("UPDATE Productos p SET p.imagenurl = :url WHERE p.idproducto = :idproducto AND p.sistema.idsistema = :idsistema AND p.eliminado = false")
	int actualizarImagen(@Param("idproducto") Integer idproducto, @Param("idsistema") Integer idsistema, @Param("url") String url);
}
