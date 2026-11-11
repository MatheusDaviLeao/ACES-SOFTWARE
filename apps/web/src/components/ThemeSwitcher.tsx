import { useEffect, useRef, useState } from 'react'

const STORAGE_KEY = 'aces-theme'
const themes = [
  { id: 'light', label: 'Claro' },
  { id: 'dark', label: 'Escuro' },
] as const

type Theme = (typeof themes)[number]['id']

function initialTheme(): Theme {
  const stored = window.localStorage.getItem(STORAGE_KEY)
  return themes.some((theme) => theme.id === stored) ? stored as Theme : 'light'
}

export function ThemeSwitcher() {
  const [theme, setTheme] = useState<Theme>(initialTheme)
  const transitionTimeout = useRef<number | null>(null)

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    window.localStorage.setItem(STORAGE_KEY, theme)
  }, [theme])

  useEffect(() => () => {
    if (transitionTimeout.current !== null) window.clearTimeout(transitionTimeout.current)
  }, [])

  function changeTheme(nextTheme: Theme) {
    if (nextTheme === theme) return
    const root = document.documentElement
    if (transitionTimeout.current !== null) window.clearTimeout(transitionTimeout.current)
    root.classList.add('theme-transition')
    setTheme(nextTheme)
    transitionTimeout.current = window.setTimeout(() => {
      root.classList.remove('theme-transition')
      transitionTimeout.current = null
    }, 300)
  }

  return <div className="theme-switcher" role="group" aria-label="Aparência da interface">
    <span className="theme-switcher-label">Tema</span>
    {themes.map((option) => <button key={option.id} type="button" className="theme-option"
      aria-pressed={theme === option.id} onClick={() => changeTheme(option.id)}>{option.label}</button>)}
  </div>
}
