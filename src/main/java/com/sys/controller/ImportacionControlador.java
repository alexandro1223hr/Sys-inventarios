package com.sys.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.sys.interfaces.ImportacionInterfaz;
import com.sys.interfaces.ImportacionInterfaz.Disponibilidad;
import com.sys.interfaces.ImportacionInterfaz.Resultado;
import com.sys.security.UsuarioAutenticado;

// Crea campos y registros: solo el dueño
@RestController
@RequestMapping("/modulos/{idmodulo}/importar")
@PreAuthorize("hasRole('DUENO')")
public class ImportacionControlador {

	@Autowired ImportacionInterfaz ii;

	// ¿Mostrar el botón "Importar desde Excel" habilitado? Solo en un módulo personalizado sin campos ni registros
	@GetMapping
	public Disponibilidad disponibilidad(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo) {
		return ii.disponibilidad(idmodulo, u.sistema());
	}

	// Multipart: archivo (.xlsx) y, opcionalmente:
	//   filaCabecera  fila donde están los nombres de columna (por defecto, la primera con contenido)
	//   tipos         "Precio=decimal;Código=texto" para corregir el tipo detectado
	//   vistaPrevia   true = solo muestra lo que se importaría, sin guardar nada
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Resultado> importar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo,
			@RequestParam("archivo") MultipartFile archivo,
			@RequestParam(required = false) Integer filaCabecera,
			@RequestParam(required = false) String tipos,
			@RequestParam(defaultValue = "false") boolean vistaPrevia) {
		Resultado r = ii.importar(idmodulo, u.sistema(), archivo, filaCabecera, tipos, vistaPrevia);
		return ResponseEntity.status(vistaPrevia ? 200 : 201).body(r);
	}
}
