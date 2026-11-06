import { useEffect, useState } from 'react'

const STORAGE_KEY = 'aces-theme'
const themes = [
  { id: 'light', label: 'Claro' },
  { id: 'soft', label: 'Suave' },
  { id: 'dark', label: 'Escuro' },
] as const

type Theme = (typeof themes)[number]['id']

function initialTheme(): Theme {
  const stored = window.localStorage.getItem(STORAGE_KEY)
  return themes.some((theme) => theme.id === stored) ? stored as Theme : 'light'
}

export function ThemeSwitcher() {
  const [theme, setTheme] = useState<Theme>(initialTheme)

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    window.localStorage.setItem(STORAGE_KEY, theme)
  }, [theme])

  return <div className="theme-switcher" role="group" aria-label="Aparência da interface">
    <span className="theme-switcher-label">Tema</span>
    {themes.map((option) => <button key={option.id} type="button" className="theme-option"
      aria-pressed={theme === option.id} onClick={() => setTheme(option.id)}>{option.label}</button>)}
  </div>
}
