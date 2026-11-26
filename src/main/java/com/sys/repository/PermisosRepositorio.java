package com.sys.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Permisos;
import com.sys.model.Permisosid;

// El segundo tipo genérico es la clase de la clave compuesta
public interface PermisosRepositorio extends CrudRepository<Permisos, Permisosid> {

	// Permiso puntual: equivale a findById(new Permisosid(idpersonal, idmodulo))
	@Query("SELECT p FROM Permisos p WHERE p.id.idpersonal = :idpersonal AND p.id.idmodulo = :idmodulo")
	Optional<Permisos> buscar(@Param("idpersonal") Integer idpersonal, @Param("idmodulo") Integer idmodulo);

	// Todo lo que puede hacer un empleado (menú y validación de acceso)
	@Query("SELECT p FROM Permisos p JOIN FETCH p.modulo m WHERE p.id.idpersonal = :idpersonal AND m.eliminado = false")
	List<Permisos> listarPorPersonal(@Param("idpersonal") Integer idpersonal);

	// Quién tiene acceso a un módulo
	@Query("SELECT p FROM Permisos p JOIN FETCH p.personal pe WHERE p.id.idmodulo = :idmodulo AND pe.eliminado = false")
	List<Permisos> listarPorModulo(@Param("idmodulo") Integer idmodulo);

	// Borrado físico (Permisos no tiene columna eliminado). Requiere @Transactional en quien lo llame
	@Modifying
	@Query("DELETE FROM Permisos p WHERE p.id.idpersonal = :idpersonal")
	int eliminarPorPersonal(@Param("idpersonal") Integer idpersonal);
}