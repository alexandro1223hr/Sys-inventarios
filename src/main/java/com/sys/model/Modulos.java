package com.sys.model;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.SQLDelete;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "modulos")
@SQLDelete(sql = "UPDATE modulos SET eliminado = true WHERE idmodulo = ?")
public class Modulos {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idmodulo;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	private String nombremodulo;
	private String predefinido; // productos | personal | ventas | movimientos | null = personalizado
	private boolean ocultable = false;
	private boolean visible = true;
	private boolean eliminado = false;

	@OneToMany(mappedBy = "modulo")
	private List<Campos> campos = new ArrayList<>();
}