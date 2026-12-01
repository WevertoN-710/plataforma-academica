package br.edu.ifpa.plataforma.perfil.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/** Curso do campus. Carregado por migração; a aplicação só lê. */
@Entity
@Immutable
@Table(schema = "nucleo", name = "curso")
public class Curso {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NivelCurso nivel;

    /** Os 3 dígitos do curso na matrícula; nulo quando não se sabe. */
    private String codigo;

    protected Curso() {
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public NivelCurso getNivel() {
        return nivel;
    }

    public String getCodigo() {
        return codigo;
    }
}
