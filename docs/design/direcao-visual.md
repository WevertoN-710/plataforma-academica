# Direção visual da versão final do frontend

Situação em 01/12/2026, branch `feature/refinamento-final-frontend`. Este documento registra
a auditoria do visual entregue no II SIEPEX (PR #7) e a direção proposta para a versão final.
Ele é a referência para decidir o que entra e o que fica de fora; as regras permanentes do
frontend ficam em `.ai-style-rules.md` (a criar).

## 1. Auditoria do visual atual

Feita com a skill `design-system` do ECC (modos de auditoria e de detecção de "AI slop"),
lendo `apps/web/src/index.css` e as telas renderizadas em 1280 px e 360 px.

| Dimensão | Nota | O que se vê | Correção proposta |
|---|---|---|---|
| Consistência de cor | 9 | 62 variáveis; nenhuma cor solta fora de `:root`. Mas a paleta é quase só verde | Um acento quente secundário, usado com parcimônia (seção 3) |
| Hierarquia tipográfica | 6 | Escala definida, mas uma fonte só, a do sistema; sobretítulos em maiúsculas espaçadas repetidos em 8 lugares | Fonte de títulos com personalidade; sobretítulo só onde orienta |
| Ritmo de espaçamento | 8 | Escala de 4 px aplicada; sobram larguras soltas no medidor (5rem, 6rem, 14rem) e no botão de remover (1.75rem) | Variáveis para essas medidas |
| Consistência de componentes | 5 | Seis telas ainda no padrão antigo: Projetos, Minhas solicitações, Publicar projeto, Perfil público, Ativação/Nova senha/Recuperação e 404. Três estilos de cartão com filete em lados diferentes. **Cartões dentro de cartões** em Sugestões e Meus projetos | Um só modelo de página e de cartão; acabar com cartão dentro de cartão |
| Responsividade | 8 | Sem rolagem lateral em 360 px; barra inferior no celular. Pontos de quebra misturados (400, 480, 639, 640 px) | Três pontos de quebra nomeados |
| Modo escuro | — | Ausente. Não é requisito agora | Fora do escopo; as variáveis já permitem fazer depois |
| Movimento | 3 | Uma única transição no arquivo; nenhum `:active`; sem regra de `prefers-reduced-motion` | Transições curtas de estado, só em CSS, com redução de movimento respeitada |
| Acessibilidade | 9 | Lighthouse 100, foco visível, contraste AA. O nome do link da marca inclui "IFPA · CAMPUS TUCURUÍ" | Manter; revisar a marca e o novo acento |
| Densidade de informação | 6 | Toda tela é uma coluna de 640 px no centro, mesmo em 1280 px: no desktop sobra metade da tela vazia | Grade de duas colunas no desktop onde houver contexto útil (perfil, filtros) |
| Acabamento | 4 | Carregamento só com o texto "Carregando…" (11 lugares); estados vazios e 404 são uma frase solta; nenhum ícone | Esqueletos de carregamento, estados vazios com ilustração leve e próxima ação, ícones SVG locais |

### Sinais de "AI slop"

| Padrão | Presente? |
|---|---|
| Degradês, roxo-para-azul, glassmorphism, animação em excesso | Não |
| Fonte do sistema sem personalidade | **Sim** |
| Tudo dentro de um cartão branco centralizado sobre fundo cinza | **Sim**, em todas as telas |
| Filete colorido de destaque repetido em todo cartão | **Sim**, em 5 componentes |
| Rótulo em maiúsculas espaçadas como enfeite | **Sim**, em 8 lugares |

**Causa da sensação de "falta personalidade":** a composição de página é a de um modelo
(cartão único centralizado), a tipografia é a do sistema, a paleta é monocromática e não
há nenhum elemento visual que ligue o produto ao lugar ou ao propósito. As cores, o contraste
e os componentes de base estão bons e ficam.

## 2. Contrato da direção

| Item | Decisão |
|---|---|
| Propósito | Aproximar quem tem competências de quem tem projetos, no campus |
| Público | Alunos (graduação e, depois, técnico integrado) e servidores do IFPA Tucuruí; uso recorrente e rápido, no celular e no computador do laboratório |
| O que se lê primeiro | Aluno: o percentual de compatibilidade. Servidor: quantas solicitações esperam resposta |
| Tom | **Editorial acadêmico, calmo e preciso.** Como um bom caderno de campo: sóbrio, legível, com detalhes cuidados. Nada de marketing |
| Detalhe memorável | **A linha d'água:** um traço ondulado fino, desenhado a partir do contorno do rio Tocantins, usado como assinatura no cabeçalho de página e nos estados vazios. É o único ornamento do sistema |
| Restrições | Sem dependências novas; nada carregado da internet; WCAG 2.2 AA; sem rolagem lateral em 360 px; textos e papéis conferidos pelos testes continuam iguais; só aparência (nada de lógica, cliente HTTP, lint ou backend) |
| Telas-alvo | 360×800 e 1440×900 |

## 3. Decisões de identidade propostas

1. **Tipografia em duas vozes.** Uma serifada de texto para títulos e números grandes
   (percentual, vagas), com a fonte do sistema para a interface. Candidatas, todas com licença
   OFL e arquivos `.woff2` guardados no próprio projeto (sem pacote npm, sem Google Fonts):
   *Source Serif 4*, *Literata* ou *Fraunces* (só nos pesos usados, para manter o tamanho baixo).
2. **Paleta com um acento quente.** O verde da marca continua principal e o vermelho continua
   só para erro. Entra um tom de areia/âmbar (as praias do lago na seca) como acento secundário,
   só para destaques e números, nunca como cor de ação. Contraste conferido antes de fixar.
3. **Composição de página, não de cartão.** Cada tela ganha um cabeçalho de página (título,
   uma linha de contexto e a ação principal) sobre a linha d'água, e o conteúdo flui na largura
   útil. No desktop, duas colunas onde há contexto: sugestões + resumo do perfil; projetos +
   filtros. Fim dos cartões dentro de cartões.
4. **Ícones e estados.** Um pequeno conjunto de ícones SVG desenhados no projeto (busca,
   vagas, prazo, equipe, mensagem, voltar). Esqueletos no carregamento, estados vazios com a
   linha d'água e uma próxima ação, página 404 com o mesmo tratamento.
5. **Movimento só em CSS.** Transições de 120 a 200 ms em foco, passagem do mouse, toque e
   abertura de blocos; tudo desligado com `prefers-reduced-motion`.

## 4. Estados de conteúdo

| Estado | Hoje | Meta |
|---|---|---|
| Carregando | Texto "Carregando…" | Esqueleto com a forma do conteúdo, sem pular o layout |
| Vazio | Frase solta | Ilustração leve (linha d'água), motivo e próxima ação |
| Erro | Aviso com símbolo (ok) | Manter; revisar texto de recuperação |
| Parcial | Não se aplica hoje | Lista com itens que falharam marcados, se surgir |
| Sucesso | Aviso com símbolo (ok) | Manter, perto da ação |
| Permissão | "Página não encontrada" (404 proposital) | Mesmo tratamento visual dos estados vazios, sem revelar o recurso |

## 5. Próximos passos

1. Aprovar as decisões da seção 3 (fonte, acento e composição).
2. Prototipar Sugestões e Meus projetos na `ui-canvas`, para ajuste direto.
3. Implementar tela por tela, com acabamento da `make-interfaces-feel-better` e rodadas da `gan-design`.
4. Registrar as regras permanentes com a `inherit-legacy-style`.
5. Verificar com `accessibility`, `browser-qa` e os revisores antes do PR.
