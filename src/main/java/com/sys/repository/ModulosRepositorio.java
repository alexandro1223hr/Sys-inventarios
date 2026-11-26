package com.sys.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Modulos;

public interface ModulosRepositorio extends CrudRepository<Modulos, Integer> {

	// Pantalla de configuración: incluye los módulos ocultos
	@Query("SELECT m FROM Modulos m WHERE m.sistema.idsistema = :idsistema AND m.eliminado = false ORDER BY m.idmodulo")
	List<Modulos> listar(@Param("idsistema") Integer idsistema);

	// Menú del usuario: solo los visibles
	@Query("SELECT m FROM Modulos m WHERE m.sistema.idsistema = :idsistema AND m.eliminado = false AND m.visible = true ORDER BY m.idmodulo")
	List<Modulos> listarVisibles(@Param("idsistema") Integer idsistema);

	@Query("SELECT m FROM Modulos m WHERE m.idmodulo = :idmodulo AND m.sistema.idsistema = :idsistema AND m.eliminado = false")
	Optional<Modulos> buscar(@Param("idmodulo") Integer idmodulo, @Param("idsistema") Integer idsistema);

	// Ej.: el módulo 'ventas' de un sistema, para validar permisos
	@Query("SELECT m FROM Modulos m WHERE m.sistema.idsistema = :idsistema AND m.predefinido = :predefinido")
	Optional<Modulos> buscarPredefinido(@Param("idsistema") Integer idsistema, @Param("predefinido") String predefinido);
}
