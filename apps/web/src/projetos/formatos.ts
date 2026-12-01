/** "2 vagas restantes de 3", ou "Sem vagas restantes". */
export function textoDasVagas(restantes: number, vagas: number) {
  if (restantes === 0) return 'Sem vagas restantes'
  return `${restantes} ${restantes === 1 ? 'vaga restante' : 'vagas restantes'} de ${vagas}`
}

/** Data e hora da API (instante) como data local. */
export function dataLocal(instante: string) {
  return new Date(instante).toLocaleDateString('pt-BR')
}
