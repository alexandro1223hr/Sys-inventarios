package com.sys.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "permisos")
public class Permisos {
	@EmbeddedId
	private Permisosid id = new Permisosid();

	@MapsId("idpersonal")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idpersonal")
	private Personal personal;

	@MapsId("idmodulo")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idmodulo")
	private Modulos modulo;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	private boolean puedever = true;
	private boolean puedecrear = false;
	private boolean puedeeditar = false;
	private boolean puedeeliminar = false;
}