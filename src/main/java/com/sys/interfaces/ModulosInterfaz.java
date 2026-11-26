package com.sys.interfaces;

import java.util.List;

import com.sys.model.Modulos;

public interface ModulosInterfaz {
	List<Modulos> listar(int idsistema);                                    // configuración: incluye los ocultos
	List<Modulos> listarVisibles(int idsistema);                            // menú del usuario
	Modulos buscar(int idmodulo, int idsistema);                            // null si no existe
	Modulos crear(int idsistema, String nombremodulo);                      // siempre personalizado (predefinido = null)
	void renombrar(int idmodulo, int idsistema, String nombremodulo);       // también permitido en los predefinidos
	void cambiarVisibilidad(int idmodulo, int idsistema, boolean visible);  // solo si ocultable; Personal: rechazar si hay empleados activos
	void eliminar(int idmodulo, int idsistema);                             // solo personalizados; los predefinidos se ocultan
}
