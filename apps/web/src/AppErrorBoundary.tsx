import { Component, type ErrorInfo, type ReactNode } from 'react'

interface State { hasError: boolean }

export class AppErrorBoundary extends Component<{ children: ReactNode }, State> {
  state: State = { hasError: false }

  static getDerivedStateFromError() { return { hasError: true } }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Falha ao renderizar o ACES', error, info)
  }

  render() {
    if (this.state.hasError) return <main className="page"><p className="eyebrow">ACES</p><h1>Não foi possível abrir esta tela.</h1><p>Atualize a página. Se o problema persistir, saia da conta e entre novamente.</p><button type="button" onClick={() => window.location.reload()}>Atualizar página</button></main>
    return this.props.children
  }
}
