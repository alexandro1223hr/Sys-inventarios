package com.sys.interfaces;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sys.model.Registros;

// Módulos personalizados. crear/editar validan los datos contra Campos
// (tipo y campos activos) y mantienen RegistrosIndice en la misma transacción.
public interface RegistrosInterfaz {
	Page<Registros> listar(int idsistema, int idmodulo, Pageable pageable);
	Page<Registros> porRangoNumerico(int idsistema, int idmodulo, int idcampo, BigDecimal min, BigDecimal max, Pageable pageable);
	Page<Registros> porRangoFecha(int idsistema, int idmodulo, int idcampo, LocalDateTime desde, LocalDateTime hasta, Pageable pageable);
	Page<Registros> porTexto(int idsistema, int idmodulo, int idcampo, String valor, Pageable pageable);
	Registros buscar(long idregistro, int idsistema);                                       // null si no existe
	Registros crear(int idsistema, int idmodulo, Map<String, Object> datos);                // datos: {"idcampo": valor}
	Registros editar(long idregistro, int idsistema, Map<String, Object> datos);
	void eliminar(long idregistro, int idsistema);                                          // borrado lógico y borra su índice
}
