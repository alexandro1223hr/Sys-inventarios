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
@Table(name = "sistemas")
@SQLDelete(sql = "UPDATE sistemas SET eliminado = true WHERE idsistema = ?")
public class Sistemas {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idsistema;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idusuario")
	private Usuarios usuario;

	private String nombrenegocio;
	private String colorprincipal;
	private String colorsecundario;
	private String logourl;
	private boolean eliminado;

	@OneToMany(mappedBy = "sistema")
	private List<Modulos> modulos = new ArrayList<>();

	@OneToMany(mappedBy = "sistema")
	private List<Personal> personal = new ArrayList<>();
}