package com.sys.interfaces;

import java.util.List;

import com.sys.model.Permisos;

// El dueño (Usuarios) tiene acceso total implícito: esto solo aplica al personal.
// Gestionar Personal y Permisos es exclusivo del dueño.
public interface PermisosInterfaz {

	enum Accion { VER, CREAR, EDITAR, ELIMINAR }

	List<Permisos> listarPorPersonal(int idpersonal, int idsistema);
	List<Permisos> listarPorModulo(int idmodulo, int idsistema);
	Permisos buscar(int idpersonal, int idmodulo, int idsistema);                   // null si no existe
	void guardar(int idsistema, Permisos p);                                        // crea o actualiza (valida que personal y módulo sean del sistema)
	void guardarTodos(int idsistema, int idpersonal, List<Permisos> permisos);      // reemplaza la matriz completa del empleado
	void eliminar(int idpersonal, int idmodulo, int idsistema);
	boolean tienePermiso(int idpersonal, int idmodulo, int idsistema, Accion accion);
}
