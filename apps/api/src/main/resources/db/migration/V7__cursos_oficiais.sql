-- Catálogo oficial de cursos do campus Tucuruí: 16 cursos, cada um com o código de 3 dígitos
-- que aparece na matrícula. Substitui os eixos genéricos da V5.
--
-- Os ids dos cursos genéricos são aproveitados: cada genérico vira o curso real mais
-- próximo, e os perfis que apontam para ele continuam válidos sem mudar. Um curso fora do
-- catálogo que ainda sobrar tem os perfis reapontados antes de ser removido.

-- 1. Nível novo: técnico subsequente.
ALTER TABLE nucleo.curso DROP CONSTRAINT ck_curso_nivel;
ALTER TABLE nucleo.curso ADD CONSTRAINT ck_curso_nivel
    CHECK (nivel IN ('TECNICO_INTEGRADO', 'TECNICO_SUBSEQUENTE', 'SUPERIOR'));

-- 2. Eletrotécnica existe em dois níveis: o nome é único só dentro do nível.
DROP INDEX nucleo.ux_curso_nome;
CREATE UNIQUE INDEX ux_curso_nivel_nome ON nucleo.curso (nivel, nome);

-- 3. Cada genérico vira o curso real indicado, mantendo o id.
UPDATE nucleo.curso AS c
   SET nome = r.nome, nivel = r.nivel, codigo = r.codigo
  FROM (VALUES
    ('Licenciatura (eixo Formação de Professores)',
        'Licenciatura em Ciências Biológicas', 'SUPERIOR', '085'),
    ('Engenharia (eixo Controle e Processos Industriais)',
        'Engenharia Sanitária e Ambiental', 'SUPERIOR', '356'),
    ('Técnico Integrado (eixo Informação e Comunicação)',
        'Informática', 'TECNICO_INTEGRADO', '229'),
    ('Técnico Integrado (eixo Infraestrutura)',
        'Edificações', 'TECNICO_INTEGRADO', '204'),
    ('Técnico Integrado (eixo Controle e Processos Industriais)',
        'Eletrotécnica', 'TECNICO_INTEGRADO', '210'),
    ('Técnico Integrado (eixo Recursos Naturais)',
        'Meio Ambiente', 'TECNICO_INTEGRADO', '220')
  ) AS r (generico, nome, nivel, codigo)
 WHERE c.nome = r.generico;

-- 4. O catálogo completo. Os que ainda não existem (pelo código) entram como novos; os que
--    existem ficam com o nome e o nível oficiais.
CREATE TEMPORARY TABLE curso_oficial (nome VARCHAR(120), nivel VARCHAR(20), codigo VARCHAR(3)) ON COMMIT DROP;
INSERT INTO curso_oficial (nome, nivel, codigo) VALUES
    ('Edificações',                          'TECNICO_INTEGRADO',   '204'),
    ('Agrimensura',                          'TECNICO_INTEGRADO',   '207'),
    ('Eletrotécnica',                        'TECNICO_INTEGRADO',   '210'),
    ('Meio Ambiente',                        'TECNICO_INTEGRADO',   '220'),
    ('Informática',                          'TECNICO_INTEGRADO',   '229'),
    ('Agropecuária',                         'TECNICO_SUBSEQUENTE', '035'),
    ('Eletrotécnica',                        'TECNICO_SUBSEQUENTE', '108'),
    ('Segurança do Trabalho',                'TECNICO_SUBSEQUENTE', '109'),
    ('Automação Industrial',                 'TECNICO_SUBSEQUENTE', '111'),
    ('Aquicultura',                          'TECNICO_SUBSEQUENTE', '157'),
    ('Licenciatura em Ciências Biológicas',  'SUPERIOR',            '085'),
    ('Tecnologia em Redes de Computadores',  'SUPERIOR',            '325'),
    ('Engenharia de Pesca',                  'SUPERIOR',            '344'),
    ('Engenharia Sanitária e Ambiental',     'SUPERIOR',            '356'),
    ('Bacharelado em Ciência da Computação', 'SUPERIOR',            '383'),
    ('Licenciatura em Letras',               'SUPERIOR',            '503');

UPDATE nucleo.curso AS c
   SET nome = o.nome, nivel = o.nivel
  FROM curso_oficial AS o
 WHERE c.codigo = o.codigo AND (c.nome, c.nivel) IS DISTINCT FROM (o.nome, o.nivel);

INSERT INTO nucleo.curso (nome, nivel, codigo)
SELECT o.nome, o.nivel, o.codigo
  FROM curso_oficial AS o
 WHERE NOT EXISTS (SELECT 1 FROM nucleo.curso AS c WHERE c.codigo = o.codigo);

-- 5. Curso que sobrou fora do catálogo: os perfis passam para um curso real do mesmo nível
--    (o de menor código) ou, se o nível não existir mais, para Ciência da Computação.
UPDATE nucleo.perfil AS p
   SET curso_id = COALESCE(
           (SELECT r.id FROM nucleo.curso AS r
             WHERE r.nivel = s.nivel AND r.codigo IN (SELECT codigo FROM curso_oficial)
             ORDER BY r.codigo LIMIT 1),
           (SELECT r.id FROM nucleo.curso AS r WHERE r.codigo = '383'))
  FROM nucleo.curso AS s
 WHERE p.curso_id = s.id
   AND (s.codigo IS NULL OR s.codigo NOT IN (SELECT codigo FROM curso_oficial));

-- Um papel de coordenação preso a um curso que vai sair não é reapontado por suposição:
-- a migração para, e alguém decide. (papel_usuario não tem chave estrangeira: outro schema.)
DO $$
BEGIN
    IF EXISTS (SELECT 1
                 FROM identidade.papel_usuario AS pu
                 JOIN nucleo.curso AS s ON s.id = pu.curso_id
                WHERE s.codigo IS NULL OR s.codigo NOT IN (SELECT codigo FROM curso_oficial)) THEN
        RAISE EXCEPTION 'Há papel de coordenação em curso fora do catálogo oficial';
    END IF;
END
$$;

DELETE FROM nucleo.curso
 WHERE codigo IS NULL OR codigo NOT IN (SELECT codigo FROM curso_oficial);

-- 6. Todo curso agora tem código.
ALTER TABLE nucleo.curso ALTER COLUMN codigo SET NOT NULL;
