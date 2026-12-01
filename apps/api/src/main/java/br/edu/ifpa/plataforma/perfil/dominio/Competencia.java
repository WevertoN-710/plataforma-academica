package br.edu.ifpa.plataforma.perfil.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

/** Item da taxonomia controlada de competências. Carregada por migração; a aplicação só lê. */
@Entity
@Immutable
@Table(schema = "nucleo", name = "competencia")
public class Competencia {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String area;

    // Coluna gerada pelo banco: nome em minúsculas e sem acentos.
    @Column(name = "nome_busca", insertable = false, updatable = false)
    private String nomeBusca;

    protected Competencia() {
    }

    /**
     * O termo buscado na mesma forma da coluna {@code nome_busca}: minúsculas e sem acentos,
     * sem os espaços das pontas.
     */
    public static String normalizarParaBusca(String termo) {
        String semAcentos = Normalizer.normalize(termo.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcentos.toLowerCase(Locale.ROOT);
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getArea() {
        return area;
    }
}
