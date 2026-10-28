import { useState } from 'react'

interface PasswordFieldProps {
  value: string
  onChange: (value: string) => void
  autoComplete: 'current-password' | 'new-password'
  label?: string
}

export function PasswordField({ value, onChange, autoComplete, label = 'Senha' }: PasswordFieldProps) {
  const [visible, setVisible] = useState(false)
  return <label>{label}
    <span className="password-input">
      <input type={visible ? 'text' : 'password'} value={value} onChange={(event) => onChange(event.target.value)} minLength={10} maxLength={72} required autoComplete={autoComplete} />
      <button type="button" className="password-toggle" onClick={() => setVisible((current) => !current)} aria-label={visible ? 'Ocultar senha' : 'Mostrar senha'} title={visible ? 'Ocultar senha' : 'Mostrar senha'}>
        <EyeIcon visible={visible} />
      </button>
    </span>
  </label>
}

function EyeIcon({ visible }: { visible: boolean }) {
  return <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6Z" /><circle cx="12" cy="12" r="2.7" />{!visible && <path d="M4 4 20 20" />}</svg>
}
