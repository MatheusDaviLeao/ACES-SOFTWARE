export function formatDateTime(value: string | null) {
  if (!value) return 'Sem medições'
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value))
}
