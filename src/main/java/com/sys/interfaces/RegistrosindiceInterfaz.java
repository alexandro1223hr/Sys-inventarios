package com.sys.interfaces;

// Mantenimiento masivo del índice. El índice de cada registro lo mantiene RegistrosInterfaz al guardar.
public interface RegistrosindiceInterfaz {
	void indexarCampo(int idcampo, int idsistema);  // backfill por lotes al marcar un campo como filtrable
	void quitarCampo(int idcampo, int idsistema);   // al desmarcar filtrable o eliminar el campo
}
