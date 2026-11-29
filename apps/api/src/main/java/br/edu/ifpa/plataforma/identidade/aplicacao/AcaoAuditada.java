package br.edu.ifpa.plataforma.identidade.aplicacao;

/** Ações do módulo registradas na trilha de auditoria. */
enum AcaoAuditada {
    CADASTRO_SOLICITADO,
    CONTA_ATIVADA,
    LOGIN_SUCESSO,
    LOGIN_FALHA,
    LOGOUT,
    SESSOES_ENCERRADAS
}
