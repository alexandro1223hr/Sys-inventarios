package com.sys.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Detalleventas;

// Solo lectura
public interface DetalleventasRepositorio extends Repository<Detalleventas, Long> {

	// Líneas de una venta (con el producto, para mostrar su nombre)
	@Query("""
		SELECT d FROM Detalleventas d JOIN FETCH d.producto
		 WHERE d.venta.idventa = :idventa AND d.sistema.idsistema = :idsistema
		 ORDER BY d.iddetalle
		""")
	List<Detalleventas> listar(@Param("idventa") Long idventa, @Param("idsistema") Integer idsistema);
}
