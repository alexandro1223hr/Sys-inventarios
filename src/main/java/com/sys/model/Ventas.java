package com.sys.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Solo lectura: las ventas se crean con pa_registrar_venta_completa
@Immutable
@Getter
@Setter
@Entity
@Table(name = "ventas")
public class Ventas {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long idventa;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	@ManyToOne(fetch = FetchType.LAZY) // null = venta del administrador
	@JoinColumn(name = "idpersonal")
	private Personal personal;

	private String cliente;
	private BigDecimal total;
	private LocalDate fecha;
	private LocalTime hora;

	@OneToMany(mappedBy = "venta")
	private List<Detalleventas> detalles = new ArrayList<>();
}