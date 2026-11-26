package com.sys.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Ventas;

// Solo lectura: las ventas se crean con ProcedimientosRepositorio.registrarVenta
// Usa PageRequest.of(pagina, tamaño) SIN Sort. Coincide con ix_ventas_sistema_fecha.
public interface VentasRepositorio extends Repository<Ventas, Long> {

	// LEFT JOIN FETCH: idpersonal es null cuando vende el administrador
	@Query(value = """
		SELECT v FROM Ventas v LEFT JOIN FETCH v.personal
		 WHERE v.sistema.idsistema = :idsistema AND v.fecha BETWEEN :desde AND :hasta
		 ORDER BY v.fecha DESC, v.hora DESC, v.idventa DESC
		""",
		countQuery = "SELECT COUNT(v) FROM Ventas v WHERE v.sistema.idsistema = :idsistema AND v.fecha BETWEEN :desde AND :hasta")
	Page<Ventas> listar(@Param("idsistema") Integer idsistema, @Param("desde") LocalDate desde,
			@Param("hasta") LocalDate hasta, Pageable pageable);

	@Query("SELECT v FROM Ventas v LEFT JOIN FETCH v.personal WHERE v.idventa = :idventa AND v.sistema.idsistema = :idsistema")
	Optional<Ventas> buscar(@Param("idventa") Long idventa, @Param("idsistema") Integer idsistema);
}
