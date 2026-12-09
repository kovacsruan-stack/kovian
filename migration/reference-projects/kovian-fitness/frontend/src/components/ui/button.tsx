import * as React from 'react'
import { cn } from '../../lib/utils'

export type ButtonProps = React.ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'default' | 'outline' | 'ghost' | 'secondary' | 'destructive'
  size?: 'default' | 'sm' | 'lg' | 'icon'
}

const baseStyles='inline-flex items-center justify-center gap-2 rounded-lg text-sm font-medium transition-colors duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50'

const variantStyles:Record<NonNullable<ButtonProps['variant']>,string>={
  default:'bg-emerald-600 text-white hover:bg-emerald-700',
  outline:'border border-border bg-card text-foreground hover:bg-muted',
  ghost:'text-muted-foreground hover:bg-muted hover:text-foreground',
  secondary:'bg-muted text-foreground hover:bg-muted/80',
  destructive:'bg-red-600 text-white hover:bg-red-700',
}

const sizeStyles:Record<NonNullable<ButtonProps['size']>,string>={
  default:'h-9 px-3.5',
  sm:'h-8 px-2.5 text-xs',
  lg:'h-10 px-4',
  icon:'h-9 w-9',
}

export const Button=React.forwardRef<HTMLButtonElement,ButtonProps>(({className,variant='default',size='default',...props},ref)=><button ref={ref} className={cn(baseStyles,variantStyles[variant],sizeStyles[size],className)} {...props}/>)
Button.displayName='Button'
