-- Módulo perfil: cursos, taxonomia de competências e perfis (RF-NUC-08, RF-NUC-09).
-- Sem chave estrangeira para identidade.usuario: schemas diferentes se ligam pela API do
-- módulo identidade, como na auditoria (ADR 0025).

CREATE TABLE nucleo.curso (
    id     UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome   VARCHAR(120) NOT NULL,
    nivel  VARCHAR(20)  NOT NULL,
    -- Os 3 dígitos do curso na matrícula. Nulo quando ainda não se sabe.
    codigo VARCHAR(3),

    CONSTRAINT ck_curso_nivel  CHECK (nivel IN ('TECNICO_INTEGRADO', 'SUPERIOR')),
    CONSTRAINT ck_curso_codigo CHECK (codigo ~ '^[0-9]{3}$')
);

CREATE UNIQUE INDEX ux_curso_nome   ON nucleo.curso (nome);
-- Vários cursos podem estar sem código: o índice único ignora os nulos.
CREATE UNIQUE INDEX ux_curso_codigo ON nucleo.curso (codigo);


CREATE TABLE nucleo.competencia (
    id    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    nome  VARCHAR(60) NOT NULL,
    area  VARCHAR(40) NOT NULL,
    -- Nome em minúsculas e sem acentos, para a busca. translate() é imutável e pode ser
    -- usado em coluna gerada, ao contrário de unaccent(). A aplicação normaliza o termo
    -- buscado do mesmo jeito.
    nome_busca VARCHAR(60) GENERATED ALWAYS AS (
        translate(lower(nome),
                  'áàâãäéèêëíìîïóòôõöúùûüçñ',
                  'aaaaaeeeeiiiiooooouuuucn')
    ) STORED
);

-- Único sem diferenciar maiúsculas: "Java" e "java" seriam a mesma competência.
CREATE UNIQUE INDEX ux_competencia_nome ON nucleo.competencia (lower(nome));


CREATE TABLE nucleo.perfil (
    usuario_id    UUID         PRIMARY KEY,
    nome_exibicao VARCHAR(80)  NOT NULL,
    -- Nulo para servidor; obrigatório para aluno (regra conferida na aplicação, que
    -- conhece o tipo da conta).
    curso_id      UUID,
    periodo       VARCHAR(30),
    apresentacao  VARCHAR(500),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    versao        BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT fk_perfil_curso FOREIGN KEY (curso_id) REFERENCES nucleo.curso (id),
    CONSTRAINT ck_perfil_nome_exibicao CHECK (char_length(nome_exibicao) BETWEEN 2 AND 80)
);


CREATE TABLE nucleo.perfil_competencia (
    usuario_id     UUID NOT NULL,
    competencia_id UUID NOT NULL,

    CONSTRAINT pk_perfil_competencia PRIMARY KEY (usuario_id, competencia_id),
    CONSTRAINT fk_perfil_competencia_perfil
        FOREIGN KEY (usuario_id) REFERENCES nucleo.perfil (usuario_id),
    CONSTRAINT fk_perfil_competencia_competencia
        FOREIGN KEY (competencia_id) REFERENCES nucleo.competencia (id)
);

-- Base da compatibilidade (tarefa 12): quem tem uma dada competência.
CREATE INDEX ix_perfil_competencia_competencia ON nucleo.perfil_competencia (competencia_id);


-- Cursos. Só o Bacharelado em Ciência da Computação está confirmado; os demais são
-- eixos genéricos, sem código, a confirmar com a secretaria do campus.
INSERT INTO nucleo.curso (nome, nivel, codigo) VALUES
    ('Bacharelado em Ciência da Computação',              'SUPERIOR',          '383'),
    ('Licenciatura (eixo Formação de Professores)',       'SUPERIOR',          NULL),
    ('Engenharia (eixo Controle e Processos Industriais)', 'SUPERIOR',          NULL),
    ('Técnico Integrado (eixo Informação e Comunicação)', 'TECNICO_INTEGRADO', NULL),
    ('Técnico Integrado (eixo Infraestrutura)',           'TECNICO_INTEGRADO', NULL),
    ('Técnico Integrado (eixo Controle e Processos Industriais)', 'TECNICO_INTEGRADO', NULL),
    ('Técnico Integrado (eixo Recursos Naturais)',        'TECNICO_INTEGRADO', NULL);


-- Taxonomia de competências: fixa, em 7 áreas.
INSERT INTO nucleo.competencia (nome, area) VALUES
    ('Java',                         'Computação'),
    ('Python',                       'Computação'),
    ('JavaScript',                   'Computação'),
    ('Banco de dados',               'Computação'),
    ('Desenvolvimento web',          'Computação'),
    ('Desenvolvimento mobile',       'Computação'),
    ('Redes de computadores',        'Computação'),
    ('Segurança da informação',      'Computação'),
    ('Inteligência artificial',      'Computação'),
    ('Ciência de dados',             'Computação'),
    ('Engenharia de software',       'Computação'),
    ('Sistemas embarcados',          'Computação'),

    ('Análise de solo',              'Ciências agrárias'),
    ('Manejo de culturas',           'Ciências agrárias'),
    ('Piscicultura',                 'Ciências agrárias'),
    ('Agroecologia',                 'Ciências agrárias'),
    ('Irrigação',                    'Ciências agrárias'),
    ('Sistemas agroflorestais',      'Ciências agrárias'),

    ('Microscopia',                  'Ciências biológicas'),
    ('Microbiologia',                'Ciências biológicas'),
    ('Ecologia de ecossistemas aquáticos', 'Ciências biológicas'),
    ('Botânica',                     'Ciências biológicas'),
    ('Educação ambiental',           'Ciências biológicas'),
    ('Coleta e análise de água',     'Ciências biológicas'),

    ('Estatística',                  'Ciências exatas'),
    ('Cálculo',                      'Ciências exatas'),
    ('Álgebra linear',               'Ciências exatas'),
    ('Física experimental',          'Ciências exatas'),
    ('Química analítica',            'Ciências exatas'),
    ('Modelagem matemática',         'Ciências exatas'),
    ('Geoprocessamento',             'Ciências exatas'),

    ('Eletrônica',                   'Engenharias'),
    ('Instalações elétricas',        'Engenharias'),
    ('Automação industrial',         'Engenharias'),
    ('Desenho técnico',              'Engenharias'),
    ('CAD',                          'Engenharias'),
    ('Energias renováveis',          'Engenharias'),
    ('Materiais de construção',      'Engenharias'),
    ('Topografia',                   'Engenharias'),

    ('Metodologia científica',       'Humanas'),
    ('Pesquisa de campo',            'Humanas'),
    ('Educação inclusiva',           'Humanas'),
    ('Extensão comunitária',         'Humanas'),
    ('Gestão de projetos',           'Humanas'),
    ('História da Amazônia',         'Humanas'),

    ('Redação científica',           'Linguagens'),
    ('Língua inglesa',               'Linguagens'),
    ('Libras',                       'Linguagens'),
    ('Oratória',                     'Linguagens'),
    ('Revisão de textos',            'Linguagens'),
    ('Divulgação científica',        'Linguagens');
