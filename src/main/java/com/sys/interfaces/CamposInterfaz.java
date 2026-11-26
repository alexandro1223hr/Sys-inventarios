package com.sys.interfaces;

import java.util.List;

import com.sys.model.Campos;

public interface CamposInterfaz {
	List<Campos> listar(int idmodulo, int idsistema);                       // configuración: incluye los ocultos
	List<Campos> listarVisibles(int idmodulo, int idsistema);               // formularios y tablas
	Campos buscar(int idcampo, int idsistema);                              // null si no existe
	Campos crear(int idsistema, int idmodulo, Campos c);                    // solo en módulos personalizados; asigna el siguiente orden
	void editar(int idcampo, int idsistema, Campos cambios);                // nombre y filtrable (activa/quita el índice). El tipo no cambia si el módulo ya tiene registros
	void cambiarVisibilidad(int idcampo, int idsistema, boolean visible);   // campos de sistema ocultables
	void reordenar(int idmodulo, int idsistema, List<Integer> idcampos);    // el orden de la lista pasa a ser el nuevo orden
	void eliminar(int idcampo, int idsistema);                              // solo personalizados; borra su índice
}
