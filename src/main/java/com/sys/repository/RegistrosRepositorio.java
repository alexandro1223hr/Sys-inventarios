package com.sys.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Registros;

// Id es Long (bigint). Toda consulta lleva idsistema: nunca se busca un registro solo por su id.
// Usa PageRequest.of(pagina, tamaño) SIN Sort: el orden ya viene en cada consulta.
public interface RegistrosRepositorio extends CrudRepository<Registros, Long> {

	@Query("SELECT r FROM Registros r WHERE r.idregistro = :idregistro AND r.sistema.idsistema = :idsistema AND r.eliminado = false")
	Optional<Registros> buscar(@Param("idregistro") Long idregistro, @Param("idsistema") Integer idsistema);

	// Para editar: trae el registro con sus filas de índice en una sola consulta
	@Query("SELECT r FROM Registros r LEFT JOIN FETCH r.indice WHERE r.idregistro = :idregistro AND r.sistema.idsistema = :idsistema AND r.eliminado = false")
	Optional<Registros> buscarConIndice(@Param("idregistro") Long idregistro, @Param("idsistema") Integer idsistema);

	// Listado clásico, más recientes primero
	@Query("SELECT r FROM Registros r WHERE r.sistema.idsistema = :idsistema AND r.modulo.idmodulo = :idmodulo AND r.eliminado = false ORDER BY r.idregistro DESC")
	Page<Registros> listar(@Param("idsistema") Integer idsistema, @Param("idmodulo") Integer idmodulo, Pageable pageable);

	// Filtro por rango numérico (usa ix_indice_numero). Para rango abierto, pasa un extremo muy grande/pequeño
	@Query("""
		SELECT r FROM Registros r JOIN r.indice i
		 WHERE r.sistema.idsistema = :idsistema AND r.modulo.idmodulo = :idmodulo AND r.eliminado = false
		   AND i.id.idcampo = :idcampo AND i.valornumero BETWEEN :min AND :max
		 ORDER BY i.valornumero DESC, r.idregistro DESC
		""")
	Page<Registros> porRangoNumerico(@Param("idsistema") Integer idsistema, @Param("idmodulo") Integer idmodulo,
			@Param("idcampo") Integer idcampo, @Param("min") BigDecimal min, @Param("max") BigDecimal max, Pageable pageable);

	// Filtro por rango de fechas (usa ix_indice_fecha)
	@Query("""
		SELECT r FROM Registros r JOIN r.indice i
		 WHERE r.sistema.idsistema = :idsistema AND r.modulo.idmodulo = :idmodulo AND r.eliminado = false
		   AND i.id.idcampo = :idcampo AND i.valorfecha BETWEEN :desde AND :hasta
		 ORDER BY i.valorfecha DESC, r.idregistro DESC
		""")
	Page<Registros> porRangoFecha(@Param("idsistema") Integer idsistema, @Param("idmodulo") Integer idmodulo,
			@Param("idcampo") Integer idcampo, @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta, Pageable pageable);

	// Igualdad de texto (el índice guarda el valor en minúsculas: envía :valor en minúsculas)
	@Query("""
		SELECT r FROM Registros r JOIN r.indice i
		 WHERE r.sistema.idsistema = :idsistema AND r.modulo.idmodulo = :idmodulo AND r.eliminado = false
		   AND i.id.idcampo = :idcampo AND i.valortexto = :valor
		 ORDER BY r.idregistro DESC
		""")
	Page<Registros> porTexto(@Param("idsistema") Integer idsistema, @Param("idmodulo") Integer idmodulo,
			@Param("idcampo") Integer idcampo, @Param("valor") String valor, Pageable pageable);

	// Backfill al marcar un campo como filtrable: recorre el módulo en lotes por idregistro.
	// Empieza con desdeid = 0L y repite con el último idregistro del lote hasta que devuelva vacío.
	@Query("SELECT r FROM Registros r WHERE r.modulo.idmodulo = :idmodulo AND r.eliminado = false AND r.idregistro > :desdeid ORDER BY r.idregistro")
	List<Registros> lote(@Param("idmodulo") Integer idmodulo, @Param("desdeid") Long desdeid, Pageable pageable);
}