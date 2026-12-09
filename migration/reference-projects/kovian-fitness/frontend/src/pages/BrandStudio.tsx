import { useEffect, useState, type ChangeEvent } from 'react'
import { Globe2, History, LockKeyhole, Palette, RotateCcw, Save, Sparkles, Upload } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card'
import { Input } from '../components/ui/input'
import { Label } from '../components/ui/label'
import { getMyBrand, saveMyBrand, suggestBrand, uploadBrandImage } from '../services/branding.service'
import { getBrandVersions, rollbackBrandVersion, type BrandVersion } from '../services/branding-versions.service'
import { getMyBrandEntitlement, assignBrandEntitlement } from '../services/branding-entitlements.service'
import { getCustomDomain, saveCustomDomain } from '../services/custom-domain.service'
import type { BrandEntitlement, BrandIdentity } from '../types/branding.types'
import toast from '../utils/toast'
import { useAuthStore } from '../store/useAuthStore'

export default function BrandStudio() {
  const { t } = useTranslation(['branding', 'common'])
  const isAdmin = useAuthStore((state) => state.roles.includes('ADMIN'))
  const [brand, setBrand] = useState<BrandIdentity | null>(null)
  const [entitlement, setEntitlement] = useState<BrandEntitlement | null>(null)
  const [versions, setVersions] = useState<BrandVersion[]>([])
  const [domain, setDomain] = useState<{ id: string; hostname: string; status: string; verificationToken: string | null; verifiedAt: string | null; sslStatus: string } | null>(null)
  const [domainInput, setDomainInput] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [adminPlan, setAdminPlan] = useState('')
  const [adminStatus, setAdminStatus] = useState('ACTIVE')

  useEffect(() => {
    void Promise.all([getMyBrand(), getMyBrandEntitlement(), getBrandVersions(), getCustomDomain()])
      .then(([currentBrand, currentEntitlement, currentVersions, currentDomain]) => {
        setBrand(currentBrand)
        setEntitlement(currentEntitlement)
        setVersions(currentVersions)
        if (currentDomain && 'hostname' in currentDomain) {
          setDomain(currentDomain)
          setDomainInput(currentDomain.hostname || '')
        }
      })
      .catch(() => toast.error(t('common:errors.loadFailed')))
      .finally(() => setLoading(false))
  }, [t])

  const updateBrand = (key: keyof BrandIdentity, value: unknown) => {
    setBrand((current) => current ? { ...current, [key]: value } : current)
  }

  const allowed = (key: keyof BrandEntitlement) => Boolean(entitlement?.[key])

  const asset = (url: string | null) => {
    if (!url) return null
    return url.startsWith('http')
      ? url
      : (import.meta.env.VITE_API_BASE_URL || 'https://fithub-api-7jau.onrender.com/api/v1') + url
  }

  const upload = async (
    event: ChangeEvent<HTMLInputElement>,
    field: 'logoUrl' | 'iconUrl' | 'coverUrl',
    purpose: 'BRAND_LOGO' | 'BRAND_ICON' | 'BRAND_COVER',
  ) => {
    const file = event.target.files?.[0]
    if (!file) return
    const permission = field === 'logoUrl' ? 'canCustomizeLogo' : field === 'iconUrl' ? 'canCustomizeIcon' : 'canCustomizeCover'
    if (!allowed(permission)) return
    try {
      setSaving(true)
      updateBrand(field, await uploadBrandImage(file, purpose))
      toast.success(t('saved'))
    } catch {
      toast.error(t('uploadFailed'))
    } finally {
      setSaving(false)
    }
  }

  const applyAi = async () => {
    if (!brand || !allowed('canUseAi')) return
    try {
      setSaving(true)
      const suggestion = await suggestBrand(brand.primaryColor)
      setBrand((current) => current ? { ...current, ...suggestion, aiGenerated: true } : current)
      toast.success(t('aiApplied'))
    } catch {
      toast.error(t('aiFailed'))
    } finally {
      setSaving(false)
    }
  }

  const save = async () => {
    if (!brand) return
    try {
      setSaving(true)
      setBrand(await saveMyBrand(brand))
      toast.success(t('saved'))
    } catch {
      toast.error(t('saveFailed'))
    } finally {
      setSaving(false)
    }
  }

  const rollback = async (id: string) => {
    if (!allowed('canRollback')) return
    try {
      setSaving(true)
      setBrand(await rollbackBrandVersion(id))
      toast.success(t('restored'))
    } catch {
      toast.error(t('restoreFailed'))
    } finally {
      setSaving(false)
    }
  }

  const saveDomain = async () => {
    if (!allowed('canUseCustomDomain') || !domainInput.trim()) return
    try {
      setSaving(true)
      const saved = await saveCustomDomain(domainInput.trim())
      setDomain(saved)
      toast.success(t('domainSaved'))
    } catch {
      toast.error(t('domainFailed'))
    } finally {
      setSaving(false)
    }
  }

  const assignPlan = async () => {
    if (!entitlement || !adminPlan) return
    try {
      setSaving(true)
      setEntitlement(await assignBrandEntitlement(entitlement.businessUnitId, adminPlan, adminStatus))
      toast.success(t('planUpdated'))
    } catch {
      toast.error(t('planUpdateFailed'))
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <div className="h-64 animate-pulse rounded-2xl bg-muted" />
  if (!brand || !entitlement) return <Card><CardContent className="p-6">{t('loadFailed')}</CardContent></Card>

  const colors = ['primaryColor', 'secondaryColor', 'accentColor', 'backgroundColor', 'surfaceColor', 'textColor', 'mutedTextColor'] as const
  const mediaFields = [
    { field: 'logoUrl' as const, permission: 'canCustomizeLogo' as const, purpose: 'BRAND_LOGO' as const },
    { field: 'iconUrl' as const, permission: 'canCustomizeIcon' as const, purpose: 'BRAND_ICON' as const },
    { field: 'coverUrl' as const, permission: 'canCustomizeCover' as const, purpose: 'BRAND_COVER' as const },
  ]

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold md:text-3xl">{t('title')}</h1>
        <p className="mt-1 text-sm text-muted-foreground">{t('subtitle')}</p>
      </header>

      <Card>
        <CardHeader><CardTitle>{t('planTitle')}</CardTitle><CardDescription>{t('planDescription')}</CardDescription></CardHeader>
        <CardContent className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div><p className="text-lg font-bold">{entitlement.planName}</p><p className="text-sm text-muted-foreground">{t('status')}: {t('statuses.' + entitlement.status)}</p></div>
          <div className="rounded-xl border border-border bg-muted/40 p-3 text-sm">{entitlement.status === 'ACTIVE' || entitlement.status === 'TRIAL' ? t('planActive') : t('planRestricted')}</div>
        </CardContent>
      </Card>

      <div className="grid gap-4 xl:grid-cols-[minmax(0,1fr),360px]">
        <Card>
          <CardHeader><CardTitle className="flex items-center gap-2"><Palette className="h-5 w-5 text-primary" />{t('identity')}</CardTitle><CardDescription>{t('identityDesc')}</CardDescription></CardHeader>
          <CardContent className="space-y-5">
            <div className="grid gap-4 md:grid-cols-2">
              <div><Label>{t('appName')}</Label><Input value={brand.displayName} onChange={(event) => updateBrand('displayName', event.target.value)} /></div>
              <div><Label>{t('font')}</Label><Input disabled={!allowed('canCustomizeFont')} value={brand.fontFamily} onChange={(event) => updateBrand('fontFamily', event.target.value)} /></div>
            </div>

            <div className="grid gap-4 md:grid-cols-3">
              {mediaFields.map(({ field, permission, purpose }) => (
                <div key={field} className="space-y-2">
                  <Label>{t(field)}</Label>
                  <label className="flex h-24 cursor-pointer items-center justify-center rounded-xl border border-dashed border-border bg-muted/50 text-sm text-muted-foreground">
                    <Upload className="mr-2 h-4 w-4" />{allowed(permission) ? t('upload') : t('locked')}
                    <input disabled={!allowed(permission)} type="file" accept="image/png,image/jpeg,image/webp,image/svg+xml" className="hidden" onChange={(event) => void upload(event, field, purpose)} />
                  </label>
                  {asset(brand[field]) && <img src={asset(brand[field])!} className="mt-2 h-16 w-full rounded-lg bg-background object-contain" alt={t(field)} />}
                </div>
              ))}
            </div>

            <div>
              <div className="mb-2 flex items-center justify-between">
                <Label>{t('colors')}</Label>
                <button type="button" onClick={() => void applyAi()} disabled={saving || !allowed('canUseAi')} className="inline-flex items-center gap-2 rounded-xl bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-50"><Sparkles className="h-4 w-4" />{allowed('canUseAi') ? t('aiSuggest') : t('locked')}</button>
              </div>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                {colors.map((key) => <div key={key} className="flex items-center gap-2 rounded-xl border border-border p-2"><input type="color" disabled={!allowed('canCustomizeColors')} value={brand[key]} onChange={(event) => updateBrand(key, event.target.value)} className="h-9 w-9 rounded-lg border-0 bg-transparent" /><div><p className="text-xs font-medium">{t(key)}</p><p className="text-xs text-muted-foreground">{brand[key]}</p></div></div>)}
              </div>
            </div>

            <div className="grid gap-4 md:grid-cols-3">
              <label className="text-sm"><Label>{t('mode')}</Label><select value={brand.themeMode} onChange={(event) => updateBrand('themeMode', event.target.value)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="LIGHT">{t('light')}</option><option value="DARK">{t('dark')}</option></select></label>
              <label className="text-sm"><Label>{t('radius')}</Label><select value={brand.radiusScale} onChange={(event) => updateBrand('radiusScale', event.target.value)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="SMALL">{t('small')}</option><option value="MEDIUM">{t('medium')}</option><option value="LARGE">{t('large')}</option></select></label>
              <label className="flex items-center gap-2 pt-7 text-sm"><input type="checkbox" disabled={!allowed('canRemovePlatformBranding')} checked={brand.poweredByVisible} onChange={(event) => updateBrand('poweredByVisible', event.target.checked)} />{t('poweredBy')}</label>
            </div>

            <button type="button" onClick={() => void save()} disabled={saving} className="inline-flex h-10 items-center gap-2 rounded-xl bg-primary px-4 text-sm font-semibold text-primary-foreground disabled:opacity-50"><Save className="h-4 w-4" />{saving ? t('saving') : t('save')}</button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader><CardTitle>{t('preview')}</CardTitle></CardHeader>
          <CardContent>
            <div style={{ background: brand.backgroundColor, color: brand.textColor }} className="rounded-2xl p-4">
              <p className="font-bold">{brand.displayName}</p>
              <p className="mt-1 text-xs opacity-70">{t('previewText')}</p>
              <div style={{ background: brand.primaryColor }} className="mt-4 rounded-xl px-4 py-3 text-sm font-semibold text-white">{t('previewAction')}</div>
            </div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader><CardTitle className="flex items-center gap-2"><History className="h-5 w-5" />{t('historyTitle')}</CardTitle><CardDescription>{t('historyDescription')}</CardDescription></CardHeader>
        <CardContent>
          {!allowed('canRollback') ? <p className="text-sm text-muted-foreground">{t('lockedByPlan')}</p> : versions.length === 0 ? <p className="text-sm text-muted-foreground">{t('noVersions')}</p> : <div className="grid gap-2 md:grid-cols-2">{versions.map((version) => <div key={version.id} className="flex items-center justify-between gap-3 rounded-xl border border-border p-3"><div><p className="text-sm font-semibold">{t('version')} {version.versionNumber}</p><p className="text-xs text-muted-foreground">{version.createdDate}</p></div><button type="button" disabled={saving} onClick={() => void rollback(version.id)} className="inline-flex items-center gap-2 rounded-xl border border-border px-3 py-2 text-xs font-semibold"><RotateCcw className="h-3.5 w-3.5" />{t('restore')}</button></div>)}</div>}
        </CardContent>
      </Card>

      <Card>
        <CardHeader><CardTitle className="flex items-center gap-2"><Globe2 className="h-5 w-5" />{t('domainTitle')}</CardTitle><CardDescription>{t('domainDescription')}</CardDescription></CardHeader>
        <CardContent>
          {allowed('canUseCustomDomain') ? <div className="space-y-3"><div className="flex flex-col gap-2 sm:flex-row"><Input value={domainInput} onChange={(event) => setDomainInput(event.target.value)} placeholder="app.seudominio.com" /><button type="button" onClick={() => void saveDomain()} disabled={saving} className="rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground">{t('saveDomain')}</button></div>{domain && <p className="text-xs text-muted-foreground">{t('domainStatus')}: {domain.status} • {domain.hostname}</p>}</div> : <div className="flex items-center gap-2 rounded-xl border border-dashed p-4 text-sm text-muted-foreground"><LockKeyhole className="h-4 w-4" />{t('lockedByPlan')}</div>}
        </CardContent>
      </Card>

      {isAdmin && <Card>
        <CardHeader><CardTitle>{t('adminPlanTitle')}</CardTitle><CardDescription>{t('adminPlanDescription')}</CardDescription></CardHeader>
        <CardContent className="grid gap-3 md:grid-cols-[1fr,1fr,auto]">
          <select value={adminPlan} onChange={(event) => setAdminPlan(event.target.value)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm"><option value="">{t('choosePlan')}</option><option value="ESSENTIAL">ESSENTIAL</option><option value="PRO">PRO</option><option value="PREMIUM">PREMIUM</option></select>
          <select value={adminStatus} onChange={(event) => setAdminStatus(event.target.value)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm"><option value="ACTIVE">{t('statuses.ACTIVE')}</option><option value="TRIAL">{t('statuses.TRIAL')}</option><option value="PAST_DUE">{t('statuses.PAST_DUE')}</option><option value="CANCELLED">{t('statuses.CANCELLED')}</option></select>
          <button type="button" onClick={() => void assignPlan()} disabled={saving || !adminPlan} className="rounded-xl border border-border px-4 py-2 text-sm font-semibold disabled:opacity-50">{t('assignPlan')}</button>
        </CardContent>
      </Card>}
    </div>
  )
}
