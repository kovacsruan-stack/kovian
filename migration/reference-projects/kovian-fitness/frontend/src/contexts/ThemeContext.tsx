/* eslint-disable react-refresh/only-export-components */
import { createContext, useContext, useEffect, useState } from 'react'
import { getMyBrand, getPublicPlatformBrand } from '../services/branding.service'
import type { BrandIdentity } from '../types/branding.types'
import { KOVIAN_BRAND, getPlatformDisplayName } from '../config/kovian-brand'

type ThemeContextType = { theme: 'light' | 'dark'; brand: BrandIdentity | null }
const ThemeContext = createContext<ThemeContextType | undefined>(undefined)

const hexToHsl = (hex: string) => {
  const n = hex.replace('#', '')
  const r = parseInt(n.slice(0, 2), 16) / 255
  const g = parseInt(n.slice(2, 4), 16) / 255
  const b = parseInt(n.slice(4, 6), 16) / 255
  const max = Math.max(r, g, b)
  const min = Math.min(r, g, b)
  let h = 0
  let s = 0
  const l = (max + min) / 2
  if (max !== min) {
    const d = max - min
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min)
    switch (max) {
      case r: h = ((g - b) / d + (g < b ? 6 : 0)) / 6; break
      case g: h = ((b - r) / d + 2) / 6; break
      default: h = ((r - g) / d + 4) / 6
    }
    h *= 1
  }
  return `${Math.round(h * 360)} ${Math.round(s * 100)}% ${Math.round(l * 100)}%`
}

const applyBrand = (brand: BrandIdentity) => {
  const root = document.documentElement
  root.style.setProperty('--primary', hexToHsl(brand.primaryColor))
  root.style.setProperty('--secondary', hexToHsl(brand.secondaryColor))
  root.style.setProperty('--accent', hexToHsl(brand.accentColor))
  root.style.setProperty('--background', hexToHsl(brand.backgroundColor))
  root.style.setProperty('--card', hexToHsl(brand.surfaceColor))
  root.style.setProperty('--foreground', hexToHsl(brand.textColor))
  root.style.setProperty('--muted-foreground', hexToHsl(brand.mutedTextColor))
  root.style.setProperty('--border', hexToHsl(brand.secondaryColor))
  root.style.setProperty('--ring', hexToHsl(brand.primaryColor))
  root.style.setProperty('--accent-foreground', hexToHsl(brand.textColor))
  root.style.setProperty('--card-foreground', hexToHsl(brand.textColor))
  root.style.setProperty('--muted', hexToHsl(brand.backgroundColor))
  root.style.setProperty('--primary-foreground', '0 0% 100%')
  root.style.setProperty('--radius', brand.radiusScale === 'SMALL' ? '0.5rem' : brand.radiusScale === 'LARGE' ? '1rem' : '0.75rem')
  root.classList.toggle('dark', brand.themeMode === 'DARK')
  root.classList.toggle('light', brand.themeMode !== 'DARK')
  root.style.fontFamily = brand.fontFamily || 'Inter, system-ui, sans-serif'
}

const applyKovianPlatformDefaults = (brand: BrandIdentity): BrandIdentity => {
  if (brand.businessUnitId) return brand
  return {
    ...brand,
    displayName: getPlatformDisplayName(brand.displayName),
    primaryColor: '#059669',
    secondaryColor: '#d1fae5',
    accentColor: '#10b981',
    backgroundColor: '#f8fafc',
    surfaceColor: '#ffffff',
    textColor: '#0f172a',
    mutedTextColor: '#64748b',
    themeMode: 'LIGHT',
    radiusScale: 'MEDIUM',
    fontFamily: 'Inter, system-ui, sans-serif',
  }
}

export const ThemeProvider = ({ children }: { children: React.ReactNode }) => {
  const [brand, setBrand] = useState<BrandIdentity | null>(null)

  useEffect(() => {
    const load = () => {
      const token = localStorage.getItem('access_token')
      const request = token ? getMyBrand() : getPublicPlatformBrand()
      request.then(raw => {
        const next = applyKovianPlatformDefaults(raw)
        setBrand(next)
        applyBrand(next)
      }).catch(() => {})
    }

    load()
    const h = () => {
      if (localStorage.getItem('access_token')) load()
    }
    window.addEventListener('fithub:business-unit-changed', h)
    return () => window.removeEventListener('fithub:business-unit-changed', h)
  }, [])

  return <ThemeContext.Provider value={{ theme: brand?.themeMode === 'DARK' ? 'dark' : 'light', brand }}>{children}</ThemeContext.Provider>
}

export const useTheme = () => {
  const context = useContext(ThemeContext)
  if (!context) throw new Error('useTheme must be used within ThemeProvider')
  return context
}
