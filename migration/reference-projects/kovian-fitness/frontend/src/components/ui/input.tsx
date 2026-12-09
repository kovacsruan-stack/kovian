import * as React from 'react'
import { cn } from '../../lib/utils'
export type InputProps=React.InputHTMLAttributes<HTMLInputElement>
export const Input=React.forwardRef<HTMLInputElement,InputProps>(({className,type,...props},ref)=><input ref={ref} type={type} className={cn('flex h-11 w-full rounded-xl border border-border bg-card px-3.5 py-2.5 text-base text-foreground transition-colors placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/15 disabled:cursor-not-allowed disabled:opacity-50 md:h-10 md:px-3 md:py-2 md:text-sm',className)} {...props}/>)
Input.displayName='Input'
