package com.sys.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Campos;

// Campos no tiene relación directa con Sistemas: el sistema se alcanza por c.modulo.sistema
public interface CamposRepositorio extends CrudRepository<Campos, Integer> {

	// Configuración: incluye los ocultos
	@Query("""
		SELECT c FROM Campos c
		 WHERE c.modulo.idmodulo = :idmodulo AND c.modulo.sistema.idsistema = :idsistema AND c.eliminado = false
		 ORDER BY c.orden, c.idcampo
		""")
	List<Campos> listar(@Param("idmodulo") Integer idmodulo, @Param("idsistema") Integer idsistema);

	// Para dibujar tablas y formularios: solo los visibles
	@Query("""
		SELECT c FROM Campos c
		 WHERE c.modulo.idmodulo = :idmodulo AND c.modulo.sistema.idsistema = :idsistema
		   AND c.eliminado = false AND c.visible = true
		 ORDER BY c.orden, c.idcampo
		""")
	List<Campos> listarVisibles(@Param("idmodulo") Integer idmodulo, @Param("idsistema") Integer idsistema);

	@Query("SELECT c FROM Campos c WHERE c.idcampo = :idcampo AND c.modulo.sistema.idsistema = :idsistema AND c.eliminado = false")
	Optional<Campos> buscar(@Param("idcampo") Integer idcampo, @Param("idsistema") Integer idsistema);
}
