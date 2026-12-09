import { Activity, ArrowDownRight, ArrowUpRight, Minus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import type { TFunction } from 'i18next'
import { Card, CardContent, CardHeader, CardTitle } from '../ui/card'
import type { ExercisePerformanceResponse } from '../../types/workout.types'
import { formatDate } from '../../lib/utils'

export const ExercisePerformancePanel = ({ performance }: { performance: ExercisePerformanceResponse }) => {
  const { t } = useTranslation(['workouts', 'common'])
  const trend = performance.performanceTrend
  const TrendIcon = trend === 'UP' ? ArrowUpRight : trend === 'DOWN' ? ArrowDownRight : Minus
  const trendClass = trend === 'UP' ? 'text-emerald-600' : trend === 'DOWN' ? 'text-amber-600' : 'text-muted-foreground'

  return (
    <Card className="mt-3 border-border">
      <CardHeader className="pb-3">
        <div className="flex items-center justify-between gap-3">
          <div>
            <CardTitle className="text-sm">{t('performance.title')}</CardTitle>
            <p className="mt-1 text-xs text-muted-foreground">{performance.exerciseName}</p>
          </div>
          <Activity className="h-4 w-4 text-primary" />
        </div>
      </CardHeader>
      <CardContent className="space-y-4">
        <div className="grid grid-cols-2 gap-2 md:grid-cols-4">
          <Metric label={t('performance.bestLoad')} value={kg(performance.bestLoadKg, t)} />
          <Metric label={t('performance.bestVolume')} value={kg(performance.bestVolumeKg, t)} />
          <Metric label={t('performance.best1rm')} value={kg(performance.bestEstimatedOneRepMaxKg, t)} />
          <Metric label={t('performance.avgRpe')} value={num(performance.averageRpe)} />
        </div>
        <div className="grid grid-cols-2 gap-2 md:grid-cols-3">
          <Metric label={t('performance.totalVolume')} value={kg(performance.totalVolumeKg, t)} />
          <Metric label={t('performance.sessions')} value={String(performance.sessionsAnalyzed)} />
          <Metric label={t('performance.reps')} value={String(performance.repsAnalyzed)} />
        </div>
        <div className="flex flex-wrap items-center gap-3 text-xs">
          <span className={'inline-flex items-center gap-1 font-semibold ' + trendClass}>
            <TrendIcon className="h-3.5 w-3.5" />
            {trendLabel(trend, t)}
          </span>
          {performance.volumeChangePercent != null && (
            <span className="text-muted-foreground">
              {t('performance.volumeChange')}: {signed(performance.volumeChangePercent)}%
            </span>
          )}
          {performance.loadChangePercent != null && (
            <span className="text-muted-foreground">
              {t('performance.loadChange')}: {signed(performance.loadChangePercent)}%
            </span>
          )}
        </div>
        {performance.sessions.length > 1 && (
          <div className="overflow-x-auto">
            <div className="flex min-w-[520px] items-end gap-2">
              {performance.sessions.map((session) => {
                const ratio = Number(session.volumeKg ?? 0) / Math.max(1, Number(performance.bestVolumeKg ?? 1))
                const height = Math.max(12, Math.min(96, ratio * 96))
                return (
                  <div key={session.date} className="flex min-w-14 flex-1 flex-col items-center gap-1">
                    <div
                      className="w-full rounded-md bg-muted"
                      style={{ height: height + 'px' }}
                      title={kg(session.volumeKg, t) + t('performance.chartSeparator') + formatDate(session.date)}
                    />
                    <span className="text-[10px] text-muted-foreground">{formatDate(session.date)}</span>
                  </div>
                )
              })}
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

const Metric = ({ label, value }: { label: string; value: string }) => (
  <div className="rounded-lg bg-muted/40 p-2">
    <span className="text-[11px] text-muted-foreground">{label}</span>
    <p className="mt-1 text-sm font-bold text-foreground">{value}</p>
  </div>
)

const kg = (value: number | null | undefined, t: TFunction) => value == null ? '—' : value + ' ' + t('performance.weightUnit')
const num = (value: number | null | undefined) => value == null ? '—' : value.toFixed(1)
const signed = (value: number) => (value >= 0 ? '+' : '') + value.toFixed(1)

const trendLabel = (value: string, t: TFunction): string => {
  if (value === 'UP') return String(t('performance.trend.up'))
  if (value === 'DOWN') return String(t('performance.trend.down'))
  if (value === 'STABLE') return String(t('performance.trend.stable'))
  return String(t('performance.trend.insufficient'))
}
