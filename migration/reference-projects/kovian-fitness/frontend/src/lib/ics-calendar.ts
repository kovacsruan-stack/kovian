export interface IcsCalendarEvent {
  uid: string
  start: Date
  end: Date
  summary: string
  status: string
}

export function parseIcsDate(value: string): Date | null {
  const match = value.match(/^(\\d{4})(\\d{2})(\\d{2})(?:T(\\d{2})(\\d{2})(\\d{2})?)?(Z|[+-]\\d{2}:?\\d{2})?$/)
  if (!match) return null

  const [, year, month, day, hour = '00', minute = '00', second = '00', zone] = match
  const yearNumber = Number(year)
  const monthNumber = Number(month)
  const dayNumber = Number(day)
  const hourNumber = Number(hour)
  const minuteNumber = Number(minute)
  const secondNumber = Number(second)

  // Date() silently rolls invalid dates (for example, February 31) into the next month.
  // Validate the calendar and clock components before constructing a timestamp.
  const daysInMonth = new Date(Date.UTC(yearNumber, monthNumber, 0)).getUTCDate()
  if (monthNumber < 1 || monthNumber > 12 || dayNumber < 1 || dayNumber > daysInMonth) return null
  if (hourNumber > 23 || minuteNumber > 59 || secondNumber > 59) return null

  if (zone && zone !== 'Z') {
    const offset = zone.match(/^[+-](\\d{2}):?(\\d{2})$/)
    if (!offset || Number(offset[1]) > 23 || Number(offset[2]) > 59) return null
  }

  const iso = year + '-' + month + '-' + day + 'T' + hour + ':' + minute + ':' + second
  const normalizedZone = zone && zone !== 'Z' && zone.length === 5 && !zone.includes(':')
    ? zone.slice(0, 3) + ':' + zone.slice(3)
    : zone
  const parsed = zone
    ? new Date(iso + normalizedZone)
    : new Date(yearNumber, monthNumber - 1, dayNumber, hourNumber, minuteNumber, secondNumber)

  return Number.isNaN(parsed.getTime()) ? null : parsed
}

function unescapeIcsText(value: string) {
  return value.replace(/\\n/gi, '\n').replace(/\\,/g, ',').replace(/\\;/g, ';').replace(/\\\\/g, '\\')
}

export function parseIcs(text: string): IcsCalendarEvent[] {
  const lines = text.replace(/\\r\\n[ \\t]/g, '').split(/\\r?\\n/)
  const result: IcsCalendarEvent[] = []
  let event: Partial<IcsCalendarEvent> | null = null

  for (const line of lines) {
    if (line === 'BEGIN:VEVENT') { event = {}; continue }
    if (line === 'END:VEVENT') {
      if (event?.uid && event.start && event.end && event.summary && event.end >= event.start) {
        result.push({ ...event, status: event.status ?? 'CONFIRMED' } as IcsCalendarEvent)
      }
      event = null
      continue
    }
    if (!event) continue

    const separator = line.indexOf(':')
    if (separator < 0) continue
    const key = line.slice(0, separator)
    const value = line.slice(separator + 1)
    if (key === 'UID') event.uid = value
    else if (key.startsWith('DTSTART')) event.start = parseIcsDate(value) ?? undefined
    else if (key.startsWith('DTEND')) event.end = parseIcsDate(value) ?? undefined
    else if (key === 'SUMMARY') event.summary = unescapeIcsText(value)
    else if (key === 'STATUS') event.status = value.toUpperCase()
  }

  return result.sort((a, b) => a.start.getTime() - b.start.getTime())
}
