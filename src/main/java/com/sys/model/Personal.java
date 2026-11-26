package com.sys.model;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.SQLDelete;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "personal")
@SQLDelete(sql = "UPDATE personal SET eliminado = true WHERE idpersonal = ?")
public class Personal {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idpersonal;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	private String nombre;
	private String dni;
	private String correo;

	@JsonIgnore
	private String contrasena;

	private boolean eliminado;

	@OneToMany(mappedBy = "personal")
	private List<Permisos> permisos = new ArrayList<>();
}