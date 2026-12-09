import * as React from 'react'
import { cn } from '../../lib/utils'
export const Card=React.forwardRef<HTMLDivElement,React.HTMLAttributes<HTMLDivElement>>(({className,...props},ref)=><div ref={ref} className={cn('rounded-2xl border border-border/70 bg-card shadow-none transition-colors',className)} {...props}/>)
Card.displayName='Card'
export const CardHeader=React.forwardRef<HTMLDivElement,React.HTMLAttributes<HTMLDivElement>>(({className,...props},ref)=><div ref={ref} className={cn('flex flex-col gap-1 p-4 md:p-5',className)} {...props}/>)
CardHeader.displayName='CardHeader'
export const CardTitle=React.forwardRef<HTMLHeadingElement,React.HTMLAttributes<HTMLHeadingElement>>(({className,...props},ref)=><h2 ref={ref} className={cn('text-base font-semibold tracking-tight text-foreground',className)} {...props}/>)
CardTitle.displayName='CardTitle'
export const CardDescription=React.forwardRef<HTMLParagraphElement,React.HTMLAttributes<HTMLParagraphElement>>(({className,...props},ref)=><p ref={ref} className={cn('text-xs leading-5 text-muted-foreground',className)} {...props}/>)
CardDescription.displayName='CardDescription'
export const CardContent=React.forwardRef<HTMLDivElement,React.HTMLAttributes<HTMLDivElement>>(({className,...props},ref)=><div ref={ref} className={cn('p-4 pt-0 md:p-5 md:pt-0',className)} {...props}/>)
CardContent.displayName='CardContent'
