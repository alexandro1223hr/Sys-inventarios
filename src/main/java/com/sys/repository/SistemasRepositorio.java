package com.sys.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Sistemas;

// Para crear un sistema usa ProcedimientosRepositorio.crearSistema (no save)
public interface SistemasRepositorio extends CrudRepository<Sistemas, Integer> {

	@Query("SELECT s FROM Sistemas s WHERE s.usuario.idusuario = :idusuario AND s.eliminado = false ORDER BY s.idsistema")
	List<Sistemas> listar(@Param("idusuario") Integer idusuario);

	@Query("SELECT s FROM Sistemas s WHERE s.idsistema = :idsistema AND s.usuario.idusuario = :idusuario AND s.eliminado = false")
	Optional<Sistemas> buscar(@Param("idsistema") Integer idsistema, @Param("idusuario") Integer idusuario);
}