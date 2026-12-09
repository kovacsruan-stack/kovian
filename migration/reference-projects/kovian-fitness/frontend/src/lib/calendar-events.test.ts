import { describe, expect, it } from 'vitest'
import { mergeCalendarEvents, type CalendarEventRecord } from './calendar-events'

const event = (uid: string, start: string, summary: string): CalendarEventRecord => ({
  uid,
  start: new Date(start),
  end: new Date(new Date(start).getTime() + 60_000),
  summary,
  status: 'SCHEDULED',
})

describe('mergeCalendarEvents', () => {
  it('combines sources in chronological order', () => {
    const merged = mergeCalendarEvents(
      [event('later', '2026-09-28T10:00:00', 'Later')],
      [event('earlier', '2026-09-28T08:00:00', 'Earlier')],
    )
    expect(merged.map(item => item.uid)).toEqual(['earlier', 'later'])
  })

  it('removes same-title events at the same instant regardless of case or whitespace', () => {
    const merged = mergeCalendarEvents(
      [event('source-a', '2026-09-28T10:00:00', 'Functional Class')],
      [event('source-b', '2026-09-28T10:00:00', ' functional class ')],
    )
    expect(merged).toHaveLength(1)
    expect(merged[0].uid).toBe('source-a')
  })

  it('preserves same-source sessions with the same title and start time', () => {
    const merged = mergeCalendarEvents(
      [event('class-a-session-1', '2026-09-28T10:00:00', 'Functional')],
      [event('class-a-session-2', '2026-09-28T10:00:00', 'Functional')],
    )
    expect(merged).toHaveLength(2)
  })

  it('does not collapse repeated events within the secondary source', () => {
    const merged = mergeCalendarEvents(
      [event('primary', '2026-09-28T08:00:00', 'Other')],
      [
        event('secondary-a', '2026-09-28T10:00:00', 'Functional'),
        event('secondary-b', '2026-09-28T10:00:00', 'Functional'),
      ],
    )
    expect(merged).toHaveLength(3)
  })

  it('preserves distinct events at the same time when titles differ', () => {
    const merged = mergeCalendarEvents(
      [event('a', '2026-09-28T10:00:00', 'Functional')],
      [event('b', '2026-09-28T10:00:00', 'Personal')],
    )
    expect(merged).toHaveLength(2)
  })
})
