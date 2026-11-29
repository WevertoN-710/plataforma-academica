-- Módulo identidade: contas, cadastros pendentes, tokens de verificação e papéis.
-- Matrícula e e-mail chegam já em minúsculas e são consultados por igualdade simples
-- (ADR 0023): os CHECKs garantem a normalização e os índices são sobre a própria coluna.

CREATE TABLE identidade.usuario (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tipo_conta           VARCHAR(20)  NOT NULL,
    matricula            VARCHAR(30),
    email                VARCHAR(254) NOT NULL,
    senha_hash           VARCHAR(255) NOT NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
    totp_segredo_cifrado TEXT,
    criado_em            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ultimo_acesso_em     TIMESTAMPTZ,
    versao               BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT ck_usuario_tipo_conta CHECK (tipo_conta IN ('ALUNO', 'SERVIDOR')),
    CONSTRAINT ck_usuario_status     CHECK (status IN ('PENDENTE', 'ATIVA', 'SUSPENSA', 'EXCLUIDA')),
    CONSTRAINT ck_usuario_email_minusculo CHECK (email = lower(email)),
    CONSTRAINT ck_usuario_matricula_minuscula CHECK (matricula = lower(matricula)),
    -- Aluno sempre tem matrícula; servidor nunca tem.
    CONSTRAINT ck_usuario_matricula_por_tipo CHECK (
        (tipo_conta = 'ALUNO'    AND matricula IS NOT NULL) OR
        (tipo_conta = 'SERVIDOR' AND matricula IS NULL)
    )
);

CREATE UNIQUE INDEX ux_usuario_email     ON identidade.usuario (email);
CREATE UNIQUE INDEX ux_usuario_matricula ON identidade.usuario (matricula);


CREATE TABLE identidade.cadastro_pendente (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    tipo_conta VARCHAR(20)  NOT NULL,
    email      VARCHAR(254) NOT NULL,
    matricula  VARCHAR(30),
    token_hash VARCHAR(128) NOT NULL,
    expira_em  TIMESTAMPTZ  NOT NULL,
    criado_em  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_cadastro_pendente_tipo_conta CHECK (tipo_conta IN ('ALUNO', 'SERVIDOR')),
    CONSTRAINT ck_cadastro_pendente_email_minusculo CHECK (email = lower(email)),
    CONSTRAINT ck_cadastro_pendente_matricula_minuscula CHECK (matricula = lower(matricula)),
    -- Mesma regra de identidade.usuario: aluno sempre tem matrícula; servidor nunca tem.
    CONSTRAINT ck_cadastro_pendente_matricula_por_tipo CHECK (
        (tipo_conta = 'ALUNO'    AND matricula IS NOT NULL) OR
        (tipo_conta = 'SERVIDOR' AND matricula IS NULL)
    ),
    CONSTRAINT ck_cadastro_pendente_expiracao CHECK (expira_em > criado_em)
);

CREATE UNIQUE INDEX ux_cadastro_pendente_token_hash ON identidade.cadastro_pendente (token_hash);
-- No máximo um pedido pendente por e-mail e por matrícula. Dois pedidos simultâneos para
-- o mesmo endereço não geram dois links válidos: o segundo esbarra no índice e é
-- tratado pela aplicação como pedido duplicado.
CREATE UNIQUE INDEX ux_cadastro_pendente_email ON identidade.cadastro_pendente (email);
CREATE UNIQUE INDEX ux_cadastro_pendente_matricula ON identidade.cadastro_pendente (matricula)
    WHERE matricula IS NOT NULL;
CREATE INDEX ix_cadastro_pendente_expira_em ON identidade.cadastro_pendente (expira_em);


CREATE TABLE identidade.token_verificacao (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id UUID         NOT NULL,
    finalidade VARCHAR(30)  NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    expira_em  TIMESTAMPTZ  NOT NULL,
    usado_em   TIMESTAMPTZ,

    CONSTRAINT fk_token_verificacao_usuario
        FOREIGN KEY (usuario_id) REFERENCES identidade.usuario (id),
    CONSTRAINT ck_token_verificacao_finalidade
        CHECK (finalidade IN ('RECUPERACAO', 'ALTERACAO_EMAIL'))
);

CREATE UNIQUE INDEX ux_token_verificacao_token_hash ON identidade.token_verificacao (token_hash);
CREATE INDEX ix_token_verificacao_usuario ON identidade.token_verificacao (usuario_id, finalidade);


CREATE TABLE identidade.papel_usuario (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id    UUID        NOT NULL,
    papel         VARCHAR(20) NOT NULL,
    curso_id      UUID,
    concedido_por UUID,
    concedido_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    revogado_em   TIMESTAMPTZ,

    CONSTRAINT fk_papel_usuario_usuario
        FOREIGN KEY (usuario_id) REFERENCES identidade.usuario (id),
    -- Nulo apenas para papéis concedidos sem um administrador: o SERVIDOR recebido
    -- automaticamente na ativação e o primeiro ADMIN, da carga inicial.
    CONSTRAINT fk_papel_usuario_concedido_por
        FOREIGN KEY (concedido_por) REFERENCES identidade.usuario (id),
    CONSTRAINT ck_papel_usuario_papel
        CHECK (papel IN ('SERVIDOR', 'COORDENACAO', 'ADMIN')),
    -- Coordenação é sempre de um curso; os demais papéis são globais.
    CONSTRAINT ck_papel_usuario_curso
        CHECK ((papel = 'COORDENACAO') = (curso_id IS NOT NULL)),
    CONSTRAINT ck_papel_usuario_revogacao
        CHECK (revogado_em IS NULL OR revogado_em >= concedido_em)
);

-- Um mesmo papel (no mesmo curso) só pode estar ativo uma vez por usuário.
CREATE UNIQUE INDEX ux_papel_usuario_ativo
    ON identidade.papel_usuario (usuario_id, papel, curso_id) NULLS NOT DISTINCT
    WHERE revogado_em IS NULL;
