import type { SVGProps } from 'react'
import { KOVIAN_BRAND, getPlatformDisplayName } from '../config/kovian-brand'
type BrandMarkProps = SVGProps<SVGSVGElement> & { showWordmark?: boolean; invert?: boolean; logoUrl?: string | null; displayName?: string; productLabel?: boolean }
const BrandMark = ({ showWordmark = false, invert = false, displayName, productLabel = false, className }: BrandMarkProps) => {
  const visibleName = productLabel ? 'KOVIAN FITNESS' : getPlatformDisplayName(displayName)
  const product = visibleName.replace(/^KOVIAN\s*/i, '') || KOVIAN_BRAND.productName
  const wordmarkClass = 'text-[15px] font-extrabold tracking-[0.18em] ' + (invert ? 'text-white' : 'text-slate-900')
  const productClass = 'mt-1 text-[8px] font-bold tracking-[0.22em] ' + (invert ? 'text-emerald-300' : 'text-primary')
  return <span className="inline-flex min-w-0 items-center gap-2" data-brand="kovian">
    <img src="/kovian-icon.svg" alt="KOVIAN" className={className ?? 'h-10 w-10 shrink-0 rounded-xl object-contain'} />
    {showWordmark && <span className="flex min-w-0 flex-col leading-none"><span className={wordmarkClass}>KOVIAN</span><span className={productClass}>{product}</span></span>}
  </span>
}
export default BrandMark
