import { useQuery } from '@tanstack/react-query'
import { buscarMeuPerfil, listarCursos } from '../shared/api/perfil'

export const CHAVE_DO_MEU_PERFIL = ['meu-perfil'] as const

/** Perfil da própria conta; `null` enquanto não foi criado. */
export function useMeuPerfil() {
  return useQuery({ queryKey: CHAVE_DO_MEU_PERFIL, queryFn: buscarMeuPerfil })
}

/** Os cursos são fixos: uma leitura por visita basta. */
export function useCursos(habilitado: boolean) {
  return useQuery({ queryKey: ['cursos'], queryFn: listarCursos, staleTime: Infinity, enabled: habilitado })
}
