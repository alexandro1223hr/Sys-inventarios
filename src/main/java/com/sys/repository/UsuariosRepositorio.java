package com.sys.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Usuarios;

public interface UsuariosRepositorio extends CrudRepository<Usuarios, Integer> {

	// lower() coincide con el índice ux_usuarios_correo
	@Query("SELECT u FROM Usuarios u WHERE lower(u.correo) = lower(:correo)")
	Optional<Usuarios> findByCorreo(@Param("correo") String correo);
}
