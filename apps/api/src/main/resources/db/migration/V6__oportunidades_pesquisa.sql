-- Módulo oportunidades (schema nucleo) e módulo pesquisa (schema pesquisa): publicação de
-- projetos, solicitações de ingresso e equipe (tarefa 12a; RF-PES-01 a 08).
-- Sem chave estrangeira entre schemas: eles se ligam pela API dos módulos (ADR 0025).

CREATE TABLE nucleo.oportunidade (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    tipo           VARCHAR(20)   NOT NULL,
    autor_id       UUID          NOT NULL,
    titulo         VARCHAR(120)  NOT NULL,
    descricao      VARCHAR(2000) NOT NULL,
    status         VARCHAR(20)   NOT NULL DEFAULT 'ABERTA',
    vagas          INTEGER       NOT NULL,
    -- Último dia em que se aceita solicitação, no fuso do campus. Nulo: sem prazo.
    inscricoes_ate DATE,
    criado_em      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    versao         BIGINT        NOT NULL DEFAULT 0,
    -- Título e descrição em minúsculas e sem acentos, para a busca (mesmo recurso da
    -- coluna nome_busca de nucleo.competencia).
    texto_busca    VARCHAR(2121) GENERATED ALWAYS AS (
        translate(lower(titulo || ' ' || descricao),
                  'áàâãäéèêëíìîïóòôõöúùûüçñ',
                  'aaaaaeeeeiiiiooooouuuucn')
    ) STORED,

    CONSTRAINT ck_oportunidade_tipo   CHECK (tipo IN ('PESQUISA')),
    CONSTRAINT ck_oportunidade_status CHECK (status IN ('ABERTA', 'ENCERRADA')),
    CONSTRAINT ck_oportunidade_titulo CHECK (char_length(titulo) BETWEEN 5 AND 120),
    CONSTRAINT ck_oportunidade_descricao CHECK (char_length(descricao) BETWEEN 1 AND 2000),
    CONSTRAINT ck_oportunidade_vagas  CHECK (vagas BETWEEN 1 AND 20)
);

-- Lista de abertas, mais recentes primeiro; e "meus projetos".
CREATE INDEX ix_oportunidade_abertas ON nucleo.oportunidade (tipo, status, criado_em DESC);
CREATE INDEX ix_oportunidade_autor   ON nucleo.oportunidade (autor_id);


-- Competências exigidas: no máximo 10 por oportunidade (RNF-SEG-24), conferido na aplicação.
CREATE TABLE nucleo.oportunidade_competencia (
    oportunidade_id UUID NOT NULL,
    competencia_id  UUID NOT NULL,

    CONSTRAINT pk_oportunidade_competencia PRIMARY KEY (oportunidade_id, competencia_id),
    CONSTRAINT fk_oportunidade_competencia_oportunidade
        FOREIGN KEY (oportunidade_id) REFERENCES nucleo.oportunidade (id),
    CONSTRAINT fk_oportunidade_competencia_competencia
        FOREIGN KEY (competencia_id) REFERENCES nucleo.competencia (id)
);

CREATE INDEX ix_oportunidade_competencia_competencia ON nucleo.oportunidade_competencia (competencia_id);


CREATE TABLE nucleo.solicitacao (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    oportunidade_id UUID        NOT NULL,
    solicitante_id  UUID        NOT NULL,
    mensagem        VARCHAR(500),
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    criada_em       TIMESTAMPTZ NOT NULL DEFAULT now(),
    respondida_em   TIMESTAMPTZ,
    -- Aceite, recusa e cancelamento simultâneos da mesma solicitação: só um vence.
    versao          BIGINT      NOT NULL DEFAULT 0,

    CONSTRAINT fk_solicitacao_oportunidade FOREIGN KEY (oportunidade_id) REFERENCES nucleo.oportunidade (id),
    CONSTRAINT ck_solicitacao_status CHECK (status IN ('PENDENTE', 'ACEITA', 'RECUSADA', 'CANCELADA')),
    -- Pendente ainda não foi respondida; as demais já foram.
    CONSTRAINT ck_solicitacao_resposta CHECK ((status = 'PENDENTE') = (respondida_em IS NULL))
);

-- Uma solicitação pendente por aluno e oportunidade (RN-05). Dois pedidos simultâneos
-- esbarram aqui, e o segundo é tratado como duplicado.
CREATE UNIQUE INDEX ux_solicitacao_pendente ON nucleo.solicitacao (oportunidade_id, solicitante_id)
    WHERE status = 'PENDENTE';
CREATE INDEX ix_solicitacao_solicitante ON nucleo.solicitacao (solicitante_id, status);
CREATE INDEX ix_solicitacao_oportunidade ON nucleo.solicitacao (oportunidade_id, status);


CREATE TABLE nucleo.participante (
    oportunidade_id UUID        NOT NULL,
    usuario_id      UUID        NOT NULL,
    papel           VARCHAR(20) NOT NULL,
    entrou_em       TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT pk_participante PRIMARY KEY (oportunidade_id, usuario_id),
    CONSTRAINT fk_participante_oportunidade FOREIGN KEY (oportunidade_id) REFERENCES nucleo.oportunidade (id),
    CONSTRAINT ck_participante_papel CHECK (papel IN ('AUTOR', 'MEMBRO'))
);

-- Um único autor por oportunidade.
CREATE UNIQUE INDEX ux_participante_autor ON nucleo.participante (oportunidade_id) WHERE papel = 'AUTOR';
CREATE INDEX ix_participante_usuario ON nucleo.participante (usuario_id);


-- O que é próprio de projeto de pesquisa ou extensão. O id é o da oportunidade.
CREATE TABLE pesquisa.projeto (
    oportunidade_id UUID        PRIMARY KEY,
    modalidade      VARCHAR(20) NOT NULL,
    -- Uma das áreas da taxonomia de competências, conferida na aplicação.
    area            VARCHAR(40) NOT NULL,
    orientador_nome VARCHAR(80),

    CONSTRAINT ck_projeto_modalidade CHECK (modalidade IN ('PESQUISA', 'EXTENSAO')),
    CONSTRAINT ck_projeto_orientador CHECK (char_length(orientador_nome) BETWEEN 2 AND 80)
);

CREATE INDEX ix_projeto_area ON pesquisa.projeto (area);
