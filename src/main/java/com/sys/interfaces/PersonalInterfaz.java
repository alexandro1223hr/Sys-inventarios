package com.sys.interfaces;

import java.util.List;

import com.sys.model.Personal;

// idsistema siempre sale del usuario autenticado, nunca del cuerpo de la petición
public interface PersonalInterfaz {
	Personal buscarPorCorreo(String correo);                                // login (aún no se conoce el sistema); null si no existe
	List<Personal> listar(int idsistema);
	Personal buscar(int idpersonal, int idsistema);                         // null si no existe
	Personal registrar(int idsistema, Personal p);                          // asigna el sistema y guarda la contraseña con hash (null = Google)
	void editar(int idpersonal, int idsistema, Personal cambios);           // nombre, dni y correo
	void cambiarContrasena(int idpersonal, int idsistema, String nueva);
	void eliminar(int idpersonal, int idsistema);                           // borrado lógico y borra sus Permisos
}
