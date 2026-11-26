package com.sys.model;

import java.time.LocalDate;
import java.time.LocalTime;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Solo lectura: se crea con pa_movimiento_inventario
@Immutable
@Getter
@Setter
@Entity
@Table(name = "movimientosinventario")
public class Movimientosinventario {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long idmovimiento;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idproducto")
	private Productos producto;

	@ManyToOne(fetch = FetchType.LAZY) // null = administrador
	@JoinColumn(name = "idpersonal")
	private Personal personal;

	@ManyToOne(fetch = FetchType.LAZY) // null = movimiento manual
	@JoinColumn(name = "idventa")
	private Ventas venta;

	private String tipo;       // Entrada | Salida | Ajuste
	private Integer cantidad;  // en 'Ajuste' es el stock resultante
	private LocalDate fecha;
	private LocalTime hora;
	private String motivo;
}