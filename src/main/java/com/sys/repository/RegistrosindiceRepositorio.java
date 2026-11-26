package com.sys.repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import com.sys.model.Registrosindice;
import com.sys.model.Registrosindiceid;

public interface RegistrosindiceRepositorio extends CrudRepository<Registrosindice, Registrosindiceid> {

	// El usuario desmarcó "filtrable" o eliminó el campo: se borra su índice en todo el módulo
	@Modifying
	@Query("DELETE FROM Registrosindice i WHERE i.id.idcampo = :idcampo")
	int eliminarPorCampo(@Param("idcampo") Integer idcampo);

	// Limpieza cuando se elimina un registro (borrado lógico no dispara el ON DELETE CASCADE)
	@Modifying
	@Query("DELETE FROM Registrosindice i WHERE i.id.idregistro = :idregistro")
	int eliminarPorRegistro(@Param("idregistro") Long idregistro);
}