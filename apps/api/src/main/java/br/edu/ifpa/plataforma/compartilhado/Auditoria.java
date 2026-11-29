package br.edu.ifpa.plataforma.compartilhado;

/**
 * Trilha de auditoria (RF-NUC-17), chamada diretamente pelos outros módulos (ADR 0025).
 * Somente de inclusão: não há como alterar nem apagar um evento registrado.
 */
public interface Auditoria {

    /**
     * Registra uma ação que deu certo, na transação da própria ação: se ela for desfeita, o
     * registro também é; se o registro falhar, a ação falha. Exige uma transação em andamento.
     */
    void registrarSucesso(EventoAuditavel evento);

    /**
     * Registra uma ação que falhou, em transação própria, para o registro sobreviver mesmo
     * que a transação de quem chama seja desfeita. Prefira chamar fora de transação: dentro
     * de uma, ocupa uma segunda conexão com o banco.
     */
    void registrarFalha(EventoAuditavel evento);
}
