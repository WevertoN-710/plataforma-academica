/**
 * Ícones da interface, desenhados no próprio projeto (traço de 2 px, 24×24), sem biblioteca
 * nem arquivo externo. Sempre decorativos: o texto ao lado diz o que significam.
 */
const DESENHOS = {
  vagas: (
    <>
      <circle cx="9" cy="8" r="3.5" />
      <path d="M2.5 20c.8-3.6 3.4-5.5 6.5-5.5s5.7 1.9 6.5 5.5" />
      <path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18.5 14.8c1.6.8 2.6 2.5 3 5.2" />
    </>
  ),
  prazo: (
    <>
      <rect x="3.5" y="5" width="17" height="15.5" rx="2" />
      <path d="M3.5 10h17M8 3v4M16 3v4" />
    </>
  ),
  mensagem: <path d="M4 5h16v11H9l-5 4z" />,
  busca: (
    <>
      <circle cx="11" cy="11" r="6.5" />
      <path d="m16 16 4.5 4.5" />
    </>
  ),
  voltar: <path d="M19 12H5M11 6l-6 6 6 6" />,
} as const

export type NomeDoIcone = keyof typeof DESENHOS

export function Icone({ nome }: { nome: NomeDoIcone }) {
  return (
    <svg
      className="icone"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      {DESENHOS[nome]}
    </svg>
  )
}
