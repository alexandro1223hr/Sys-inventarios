package com.sys.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Personal;

public interface PersonalRepositorio extends CrudRepository<Personal, Integer> {

	// LOGIN: en el login aún no conoces el sistema. El correo es único entre empleados activos
	// (ux_personal_correo), así que basta el correo; el sistema se obtiene del propio empleado.
	// JOIN FETCH evita LazyInitializationException y se descartan sistemas eliminados.
	@Query("""
		SELECT p FROM Personal p JOIN FETCH p.sistema s
		 WHERE lower(p.correo) = lower(:correo) AND p.eliminado = false AND s.eliminado = false
		""")
	Optional<Personal> findByCorreo(@Param("correo") String correo);

	@Query("SELECT p FROM Personal p WHERE p.sistema.idsistema = :idsistema AND p.eliminado = false ORDER BY p.nombre")
	List<Personal> listar(@Param("idsistema") Integer idsistema);

	@Query("SELECT p FROM Personal p WHERE p.idpersonal = :idpersonal AND p.sistema.idsistema = :idsistema AND p.eliminado = false")
	Optional<Personal> buscar(@Param("idpersonal") Integer idpersonal, @Param("idsistema") Integer idsistema);
}
