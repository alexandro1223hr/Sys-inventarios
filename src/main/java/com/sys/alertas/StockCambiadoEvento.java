package com.sys.alertas;

import java.util.Map;

/**
 * Se publica al registrar una venta o un movimiento.
 * stockAntes: stock de cada producto afectado ANTES del cambio (idproducto -> stock).
 */
public record StockCambiadoEvento(int idsistema, Map<Integer, Integer> stockAntes) {}
