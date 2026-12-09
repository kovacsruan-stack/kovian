export interface CalendarEventRecord {
  uid: string
  start: Date
  end: Date
  summary: string
  status: string
}

function eventKey(event: CalendarEventRecord): string {
  return `${event.start.getTime()}|${event.summary.trim().toLocaleLowerCase()}`
}

/**
 * Merge independently owned calendar sources.
 *
 * Duplicate suppression is intentionally cross-source only: two distinct sessions
 * from the same source may legitimately share a title and start time.
 */
export function mergeCalendarEvents<T extends CalendarEventRecord>(primary: T[], secondary: T[]): T[] {
  const primaryKeys = new Set(primary.map(eventKey))
  const merged = [
    ...primary,
    ...secondary.filter(event => !primaryKeys.has(eventKey(event))),
  ]

  return merged.sort((a, b) => a.start.getTime() - b.start.getTime())
}
