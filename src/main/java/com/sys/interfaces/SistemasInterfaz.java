package com.sys.interfaces;

import java.util.List;

import com.sys.model.Sistemas;

// idusuario siempre sale del usuario autenticado, nunca del cuerpo de la petición
public interface SistemasInterfaz {
	List<Sistemas> listar(int idusuario);
	Sistemas buscarActual(int idsistema);                           // para el personal: datos del sistema al que pertenece; null si no existe
	Sistemas buscar(int idsistema, int idusuario);                  // null si no existe
	int crear(int idusuario, Sistemas s);                           // usa pa_crear_sistema (crea módulos y campos predefinidos); devuelve idsistema
	void editar(int idsistema, int idusuario, Sistemas cambios);    // nombre, colores y logo
	void eliminar(int idsistema, int idusuario);                    // borrado lógico
}
