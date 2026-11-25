import type { ContributionSummary } from '@aces/shared'

type ContributionLevel = {
  name: string
  minimum: number
  nextMinimum: number | null
  description: string
  icon: string
  tone: 'welcome' | 'explorer' | 'contributor' | 'guide' | 'reference'
}

const levels: ContributionLevel[] = [
  { name: 'Boas-vindas', minimum: 0, nextMinimum: 1, description: 'Sua primeira contribuição começa aqui.', icon: '✦', tone: 'welcome' },
  { name: 'Explorador', minimum: 1, nextMinimum: 5, description: 'Você começou a compartilhar experiências.', icon: '⌁', tone: 'explorer' },
  { name: 'Colaborador', minimum: 5, nextMinimum: 10, description: 'Seus relatos ajudam a ampliar o catálogo.', icon: '✺', tone: 'contributor' },
  { name: 'Guia da comunidade', minimum: 10, nextMinimum: 25, description: 'Você oferece referências para outras pessoas.', icon: '✹', tone: 'guide' },
  { name: 'Referência ACES', minimum: 25, nextMinimum: null, description: 'Sua participação fortalece a comunidade.', icon: '✧', tone: 'reference' },
]

export function contributionLevelFor(reviewCount: number): ContributionLevel {
  return [...levels].reverse().find((level) => reviewCount >= level.minimum) ?? levels[0]
}

export function ContributionProfile({ summary, compact = false }: { summary: ContributionSummary, compact?: boolean }) {
  const level = contributionLevelFor(summary.publishedReviewCount)
  const remaining = level.nextMinimum === null ? 0 : level.nextMinimum - summary.publishedReviewCount
  const progress = level.nextMinimum === null ? 100
    : ((summary.publishedReviewCount - level.minimum) / (level.nextMinimum - level.minimum)) * 100

  return <section className={`contribution-profile contribution-${level.tone} ${compact ? 'contribution-profile-compact' : ''}`} aria-label="Seu nível de contribuição">
    <div className="contribution-frame" aria-hidden="true"><span>{level.icon}</span></div>
    <div className="contribution-content">
      <p className="contribution-kicker">Nível de contribuição</p>
      <h2>{level.name}</h2>
      {!compact && <p>{level.description}</p>}
      <div className="contribution-count"><strong>{summary.publishedReviewCount}</strong><span>{summary.publishedReviewCount === 1 ? 'avaliação publicada' : 'avaliações publicadas'}</span></div>
      {level.nextMinimum !== null && <>
        <div className="contribution-progress" role="progressbar" aria-label="Progresso para o próximo nível" aria-valuemin={0} aria-valuemax={level.nextMinimum - level.minimum} aria-valuenow={summary.publishedReviewCount - level.minimum}>
          <span style={{ width: `${Math.max(0, Math.min(progress, 100))}%` }} />
        </div>
        <small>Faltam {remaining} {remaining === 1 ? 'avaliação' : 'avaliações'} para o próximo nível.</small>
      </>}
      {level.nextMinimum === null && <small>Você alcançou o nível máximo atual.</small>}
    </div>
  </section>
}
