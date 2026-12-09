import { motion } from 'framer-motion'
import { Card, CardContent } from './card'
import type { IconType } from '../../lib/utils'

type MetricCardProps={icon:IconType;title:string;value:string|number;label?:string;tone?:string}

export const MetricCard=({icon:Icon,title,value,label}:MetricCardProps)=>(
  <motion.div initial={{opacity:0,y:6}} animate={{opacity:1,y:0}} transition={{duration:.18}}>
    <Card className="h-full">
      <CardContent className="flex min-h-[104px] items-center justify-between gap-3 p-4">
        <div className="min-w-0">
          <p className="truncate text-[11px] font-medium text-muted-foreground">{title}</p>
          <p className="mt-1 text-xl font-bold tracking-tight text-foreground">{value}</p>
          {label&&<p className="mt-1 line-clamp-1 text-[11px] text-muted-foreground">{label}</p>}
        </div>
        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-emerald-50 text-emerald-700">
          <Icon className="h-4 w-4"/>
        </div>
      </CardContent>
    </Card>
  </motion.div>
)
