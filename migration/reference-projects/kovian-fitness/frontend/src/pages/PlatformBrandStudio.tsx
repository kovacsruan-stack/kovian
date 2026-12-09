import { useEffect, useState, type ChangeEvent } from 'react'
import { Palette, Save } from 'lucide-react'
import { getPlatformBrand, savePlatformBrand, uploadBrandImage } from '../services/branding.service'
import type { BrandIdentity } from '../types/branding.types'
import toast from '../utils/toast'

export default function PlatformBrandStudio() {
  const [brand, setBrand] = useState<BrandIdentity | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    void getPlatformBrand()
      .then(setBrand)
      .catch(() => toast.error('Não foi possível carregar a marca da plataforma.'))
      .finally(() => setLoading(false))
  }, [])

  const set = (key: keyof BrandIdentity, value: string | boolean) => {
    setBrand((current) => current ? { ...current, [key]: value } : current)
  }

  const save = async () => {
    if (!brand) return
    setSaving(true)
    try {
      const saved = await savePlatformBrand(brand)
      setBrand(saved)
      toast.success('Marca da plataforma salva.')
    } catch {
      toast.error('Não foi possível salvar a marca da plataforma.')
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <div className="h-64 animate-pulse rounded-2xl bg-muted" />
  if (!brand) return <div className="rounded-2xl border border-border bg-card p-6">Não foi possível carregar a identidade.</div>

  const colors = ['primaryColor', 'secondaryColor', 'accentColor', 'backgroundColor', 'surfaceColor', 'textColor'] as const

  return (
    <div className="space-y-6">
      <header>
        <p className="text-xs font-bold uppercase tracking-[0.18em] text-primary">Plataforma</p>
        <h1 className="mt-2 text-2xl font-bold md:text-3xl">Marca da plataforma</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Identidade oficial exibida antes de uma unidade profissional aplicar sua própria marca.
        </p>
      </header>

      <div className="grid gap-4 xl:grid-cols-[minmax(0,1fr),360px]">
        <section className="rounded-2xl border border-border bg-card p-6">
          <div className="flex items-center gap-2">
            <Palette className="h-5 w-5 text-primary" />
            <h2 className="font-bold">Identidade</h2>
          </div>

          <div className="mt-5 grid gap-4 md:grid-cols-2">
            <label className="text-sm">
              <span className="mb-1.5 block text-xs font-semibold">Nome da plataforma</span>
              <input
                value={brand.displayName}
                onChange={(event) => set('displayName', event.target.value)}
                className="w-full rounded-xl border border-border bg-background px-3 py-2.5"
              />
            </label>

            <div className="text-sm">
              <span className="mb-1.5 block text-xs font-semibold">Logo</span>
              <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-dashed border-border bg-muted/40 px-3 py-2.5 text-sm text-muted-foreground">
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp,image/svg+xml"
                  className="hidden"
                  onChange={async (event: ChangeEvent<HTMLInputElement>) => {
                    const file = event.target.files?.[0]
                    if (!file) return
                    try {
                      setSaving(true)
                      const url = await uploadBrandImage(file, 'BRAND_LOGO')
                      set('logoUrl', url)
                      toast.success('Logo enviada. Salve para aplicar.')
                    } catch {
                      toast.error('Não foi possível enviar a logo.')
                    } finally {
                      setSaving(false)
                    }
                  }}
                />
                Escolher logo
              </label>
            </div>
          </div>

          <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {colors.map((key) => (
              <label key={key} className="rounded-xl border border-border p-3">
                <span className="block text-xs font-semibold">{key.replace('Color', '')}</span>
                <input
                  type="color"
                  value={brand[key]}
                  onChange={(event) => set(key, event.target.value)}
                  className="mt-2 h-10 w-full cursor-pointer"
                />
              </label>
            ))}
          </div>

          <div className="mt-5 flex items-center justify-between gap-3">
            <label className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                checked={brand.poweredByVisible}
                onChange={(event) => set('poweredByVisible', event.target.checked)}
              />
              Exibir marca da plataforma
            </label>
            <button
              type="button"
              onClick={() => void save()}
              disabled={saving}
              className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground disabled:opacity-50"
            >
              <Save className="h-4 w-4" />
              {saving ? 'Salvando...' : 'Salvar marca'}
            </button>
          </div>
        </section>

        <aside className="rounded-2xl border border-border bg-card p-6">
          <h2 className="font-bold">Prévia</h2>
          <div
            className="mt-4 rounded-2xl p-5"
            style={{ background: brand.backgroundColor, color: brand.textColor }}
          >
            <div className="flex items-center gap-3">
              {brand.logoUrl ? (
                <img src={brand.logoUrl} alt="" className="h-10 w-10 rounded-xl bg-white object-contain" />
              ) : (
                <div className="h-10 w-10 rounded-xl" style={{ background: brand.primaryColor }} />
              )}
              <div>
                <p className="font-bold">{brand.displayName}</p>
                <p className="text-xs opacity-70">Experiência padrão da plataforma</p>
              </div>
            </div>
            <div
              className="mt-5 rounded-xl px-4 py-3 text-sm font-semibold text-white"
              style={{ background: brand.primaryColor }}
            >
              Ação principal
            </div>
          </div>
        </aside>
      </div>
    </div>
  )
}
