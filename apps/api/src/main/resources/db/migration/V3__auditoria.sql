-- Trilha de auditoria, somente de inclusão (RF-NUC-17). Sem chaves estrangeiras: o evento
-- continua válido se o alvo deixar de existir, e a auditoria não depende de nenhum módulo
-- (ADR 0025).

CREATE TABLE auditoria.evento_auditoria (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    ocorrido_em TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Nulo em ações anônimas ou do próprio sistema.
    ator_id     UUID,
    acao        VARCHAR(60) NOT NULL,
    alvo_tipo   VARCHAR(40),
    alvo_id     UUID,
    -- 45 caracteres comportam qualquer IPv6, inclusive com IPv4 embutido.
    origem_ip   VARCHAR(45),
    resultado   VARCHAR(10) NOT NULL,
    detalhes    JSONB,

    CONSTRAINT ck_evento_auditoria_resultado CHECK (resultado IN ('SUCESSO', 'FALHA'))
);

CREATE INDEX ix_evento_auditoria_ocorrido_em ON auditoria.evento_auditoria (ocorrido_em);
CREATE INDEX ix_evento_auditoria_ator        ON auditoria.evento_auditoria (ator_id);


CREATE FUNCTION auditoria.recusar_alteracao() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'A trilha de auditoria é somente de inclusão: % não é permitido', TG_OP
        USING ERRCODE = 'insufficient_privilege';
END;
$$;

-- Por comando, e não por linha: recusa mesmo quando nenhuma linha seria atingida, e é a
-- única forma de alcançar o TRUNCATE, que apagaria tudo sem disparar gatilhos por linha.
CREATE TRIGGER tg_evento_auditoria_somente_inclusao
    BEFORE UPDATE OR DELETE OR TRUNCATE ON auditoria.evento_auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION auditoria.recusar_alteracao();
