package com.sys.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import com.sys.interfaces.ModulosInterfaz;
import com.sys.interfaces.PermisosInterfaz;
import com.sys.interfaces.PermisosInterfaz.Accion;
import com.sys.model.Modulos;

/**
 * Permisos por módulo. El dueño siempre pasa; el personal necesita el permiso en el módulo.
 * tienePermiso consulta la base en cada llamada, así que un empleado eliminado pierde el acceso
 * de inmediato aunque su token siga vigente.
 */
@Component
public class Acceso {

	@Autowired ModulosInterfaz mi;
	@Autowired PermisosInterfaz pi;

	/** Módulo predefinido: "productos", "ventas" o "movimientos". */
	public void exigir(UsuarioAutenticado u, String predefinido, Accion accion) {
		if (u.esDueno()) return;
		Integer idmodulo = mi.listar(u.sistema()).stream()
				.filter(m -> predefinido.equals(m.getPredefinido()))
				.map(Modulos::getIdmodulo)
				.findFirst().orElse(null);
		comprobar(u, idmodulo, accion);
	}

	/** Módulo cualquiera (personalizado o no), por id. */
	public void exigir(UsuarioAutenticado u, int idmodulo, Accion accion) {
		if (u.esDueno()) return;
		comprobar(u, idmodulo, accion);
	}

	private void comprobar(UsuarioAutenticado u, Integer idmodulo, Accion accion) {
		if (idmodulo == null || !pi.tienePermiso(u.idpersonal(), idmodulo, u.sistema(), accion)) {
			throw new AccessDeniedException("No tienes permiso para esta acción");
		}
	}
}
