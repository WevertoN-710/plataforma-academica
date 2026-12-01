/** "2 vagas restantes de 3", ou "Sem vagas restantes". */
export function textoDasVagas(restantes: number, vagas: number) {
  if (restantes === 0) return 'Sem vagas restantes'
  return `${restantes} ${restantes === 1 ? 'vaga restante' : 'vagas restantes'} de ${vagas}`
}

/** Até duas iniciais do nome (sem "Prof." ou "Profa."), para avatares decorativos. */
export function iniciais(nome: string | null) {
  if (!nome) return '?'
  const partes = nome
    .replace(/^(Profa?\.)\s+/i, '')
    .split(/\s+/)
    .filter(Boolean)
  const primeira = partes[0]?.[0] ?? ''
  const ultima = partes.length > 1 ? partes[partes.length - 1][0] : ''
  return (primeira + ultima).toUpperCase() || '?'
}

/** Data e hora da API (instante) como data local. */
export function dataLocal(instante: string) {
  return new Date(instante).toLocaleDateString('pt-BR')
}
