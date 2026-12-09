export const KOVIAN_BRAND = {
  ecosystemName: 'KOVIAN',
  productName: 'KOVIAN FITNESS',
  productShortName: 'KOVIAN Fitness',
  aiName: 'KOVI AI',
  tagline: 'Technology forged for human performance.',
  taglinePt: 'Tecnologia forjada para a evolução humana.',
  background: '#080B0F',
  text: '#FFFFFF',
  mutedText: '#AEB7C2',
  accent: '#00D68F',
  surface: '#10161D',
  border: '#26313B',
  silver: '#D4D8E1',
} as const

export const isLegacyPlatformName = (name?: string | null) =>
  !name || ['team rk', 'fithub', 'rk', 'rk / team rk'].includes(name.trim().toLowerCase())

export const getPlatformDisplayName = (name?: string | null) =>
  isLegacyPlatformName(name) ? KOVIAN_BRAND.productName : name!
