import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { DeviceStatus, ManagedDevice } from '@aces/shared'
import { Link } from 'react-router'
import { useState } from 'react'
import { createDevice, deleteDevice, getEstablishments, getManagedDevices, updateDevice } from '../services/api'
import { useAuth } from '../auth/useAuth'
import { formatDateTime } from '../utils/formatting'

type DeviceForm = {
  establishmentId: string
  displayName: string
  hardwareVersion: string
  status: DeviceStatus
}

const emptyForm: DeviceForm = { establishmentId: '', displayName: '', hardwareVersion: '', status: 'ACTIVE' }

export function DeviceManagementPage() {
  const { token, user, logout } = useAuth()
  const queryClient = useQueryClient()
  const [form, setForm] = useState<DeviceForm>(emptyForm)
  const [editing, setEditing] = useState<ManagedDevice | null>(null)
  const establishmentId = Number(form.establishmentId)
  const hasEstablishment = Number.isSafeInteger(establishmentId) && establishmentId > 0
  const places = useQuery({ queryKey: ['establishments'], queryFn: getEstablishments })
  const devices = useQuery({
    queryKey: ['admin-devices', establishmentId],
    queryFn: () => getManagedDevices(token!, establishmentId),
    enabled: Boolean(token) && hasEstablishment,
  })
  const invalidateDevices = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['admin-devices'] }),
      queryClient.invalidateQueries({ queryKey: ['technical-devices'] }),
      queryClient.invalidateQueries({ queryKey: ['technical-establishments'] }),
    ])
  }
  const create = useMutation({
    mutationFn: () => createDevice(token!, toRequest(form)),
    onSuccess: async () => {
      await invalidateDevices()
      setForm((current) => ({ ...emptyForm, establishmentId: current.establishmentId }))
    },
  })
  const update = useMutation({
    mutationFn: () => updateDevice(token!, editing!.id, toRequest(form)),
    onSuccess: async () => {
      await invalidateDevices()
      setEditing(null)
      setForm((current) => ({ ...emptyForm, establishmentId: current.establishmentId }))
    },
  })
  const remove = useMutation({
    mutationFn: (deviceId: number) => deleteDevice(token!, deviceId),
    onSuccess: async (_, deviceId) => {
      await invalidateDevices()
      if (editing?.id === deviceId) cancelEditing()
    },
  })
  const save = () => editing ? update.mutate() : create.mutate()
  const pending = create.isPending || update.isPending
  const error = create.error ?? update.error ?? remove.error

  function startEditing(device: ManagedDevice) {
    setEditing(device)
    setForm({
      establishmentId: String(device.establishmentId),
      displayName: device.displayName,
      hardwareVersion: device.hardwareVersion,
      status: device.status,
    })
  }

  function cancelEditing() {
    setEditing(null)
    setForm((current) => ({ ...emptyForm, establishmentId: current.establishmentId }))
  }

  return <main className="page">
    <nav className="top-nav"><Link to="/">← Aplicativo</Link><span>{user?.displayName} · <button className="text-button" onClick={logout}>Sair</button></span></nav>
    <p className="eyebrow">Administração</p><h1>Gerenciar dispositivos</h1>
    <p className="intro">Vincule dispositivos de aquisição aos locais. O dispositivo mantém o histórico no local de origem: se já tiver sessões, não pode ser movido.</p>
    <div className="admin-device-layout">
      <form className="auth-form" onSubmit={(event) => { event.preventDefault(); save() }}>
        <h2>{editing ? `Editar ${editing.displayName}` : 'Cadastrar dispositivo'}</h2>
        <label>Local<select required value={form.establishmentId} onChange={(event) => setForm({ ...form, establishmentId: event.target.value })}>
          <option value="">Selecione um local</option>{places.data?.map((place) => <option key={place.id} value={place.id}>{place.name}</option>)}
        </select></label>
        <label>Nome do dispositivo<input required maxLength={100} value={form.displayName} onChange={(event) => setForm({ ...form, displayName: event.target.value })} placeholder="Ex.: Sensor recepção" /></label>
        <label>Versão do hardware<input required maxLength={80} value={form.hardwareVersion} onChange={(event) => setForm({ ...form, hardwareVersion: event.target.value })} placeholder="Ex.: aces-v1" /></label>
        <label>Estado<select value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value as DeviceStatus })}><option value="ACTIVE">Ativo</option><option value="INACTIVE">Inativo</option><option value="ERROR">Com erro</option></select></label>
        <div className="form-actions"><button type="submit" disabled={pending || !hasEstablishment}>{pending ? 'Salvando…' : editing ? 'Salvar alterações' : 'Cadastrar dispositivo'}</button>{editing && <button type="button" className="secondary-button" onClick={cancelEditing}>Cancelar</button>}</div>
        {error && <p className="error">{error.message}</p>}
      </form>
      <section className="technical-section device-management-list"><div className="section-heading"><div><p className="section-label">Dispositivos vinculados</p><h2>{hasEstablishment ? places.data?.find((place) => place.id === establishmentId)?.name ?? 'Local selecionado' : 'Selecione um local'}</h2></div><p>Edite a identificação, a versão ou o estado conforme a operação técnica.</p></div>
        {devices.isPending && <p>Carregando dispositivos…</p>}{devices.isError && <p className="error">{devices.error.message}</p>}
        {hasEstablishment && devices.data?.length === 0 && <p>Nenhum dispositivo vinculado a este local.</p>}
        <div className="device-list">{devices.data?.map((device) => <article key={device.id} className="device-card"><div><strong>{device.displayName}</strong><p>{device.hardwareVersion}</p><p className="device-code">Código Magic: <strong>{device.deviceCode}</strong></p></div><div><span className={`device-status ${device.status.toLowerCase()}`}>{deviceStatusLabel(device.status)}</span><small>Última medição: {formatDateTime(device.lastMeasurementAt)}</small><button type="button" className="secondary-button" onClick={() => startEditing(device)}>Editar</button><button type="button" className="danger-button" disabled={remove.isPending} onClick={() => { if (window.confirm(`Remover o dispositivo “${device.displayName}”? Esta ação não pode ser desfeita.`)) remove.mutate(device.id) }}>{remove.isPending ? 'Removendo…' : 'Remover'}</button></div></article>)}</div>
      </section>
    </div>
  </main>
}

function toRequest(form: DeviceForm) {
  return { establishmentId: Number(form.establishmentId), displayName: form.displayName, hardwareVersion: form.hardwareVersion, status: form.status }
}

function deviceStatusLabel(status: DeviceStatus) {
  return ({ ACTIVE: 'Ativo', INACTIVE: 'Inativo', ERROR: 'Com erro' })[status]
}
