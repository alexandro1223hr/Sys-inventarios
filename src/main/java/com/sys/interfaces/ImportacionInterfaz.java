package com.sys.interfaces;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

/** Importación de un módulo personalizado desde un archivo Excel (.xlsx). */
public interface ImportacionInterfaz {

	record Disponibilidad(boolean disponible, String motivo) {}

	record Columna(String nombre, String tipo, boolean filtrable) {}

	/** muestra: las primeras filas tal como quedarían guardadas, para confirmar antes de importar. */
	record Resultado(boolean importado, String hoja, int filaCabecera, List<Columna> columnas,
			int registros, List<String> advertencias, List<List<String>> muestra) {}

	// El botón "Importar desde Excel" se habilita solo si disponible = true
	// (módulo personalizado, sin campos y sin registros). motivo explica por qué no.
	Disponibilidad disponibilidad(int idmodulo, int idsistema);

	// Lee la primera hoja: la primera fila con contenido (o filaCabecera, 1-based) son los campos y el resto, registros.
	// tipos (opcional): fuerza el tipo de columnas, "Precio=decimal;Código=texto". soloVista = valida y devuelve el
	// resultado sin guardar nada. Todo o nada: si hay un valor inválido no se crea ni un campo ni un registro.
	Resultado importar(int idmodulo, int idsistema, MultipartFile archivo, Integer filaCabecera, String tipos, boolean soloVista);
}
