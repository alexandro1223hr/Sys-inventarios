package com.sys.repository;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Movimientosinventario;

// Solo lectura: se crean con ProcedimientosRepositorio.registrarMovimiento
// Usa PageRequest.of(pagina, tamaño) SIN Sort.
public interface MovimientosinventarioRepositorio extends Repository<Movimientosinventario, Long> {

	// Historial general por fechas (usa ix_mov_sistema_fecha)
	@Query(value = """
		SELECT m FROM Movimientosinventario m JOIN FETCH m.producto LEFT JOIN FETCH m.personal
		 WHERE m.sistema.idsistema = :idsistema AND m.fecha BETWEEN :desde AND :hasta
		 ORDER BY m.fecha DESC, m.hora DESC, m.idmovimiento DESC
		""",
		countQuery = "SELECT COUNT(m) FROM Movimientosinventario m WHERE m.sistema.idsistema = :idsistema AND m.fecha BETWEEN :desde AND :hasta")
	Page<Movimientosinventario> listar(@Param("idsistema") Integer idsistema, @Param("desde") LocalDate desde,
			@Param("hasta") LocalDate hasta, Pageable pageable);

	// Kardex de un producto (usa ix_mov_producto)
	@Query(value = """
		SELECT m FROM Movimientosinventario m LEFT JOIN FETCH m.personal
		 WHERE m.producto.idproducto = :idproducto AND m.sistema.idsistema = :idsistema
		 ORDER BY m.fecha DESC, m.hora DESC, m.idmovimiento DESC
		""",
		countQuery = "SELECT COUNT(m) FROM Movimientosinventario m WHERE m.producto.idproducto = :idproducto AND m.sistema.idsistema = :idsistema")
	Page<Movimientosinventario> porProducto(@Param("idproducto") Integer idproducto,
			@Param("idsistema") Integer idsistema, Pageable pageable);
}
