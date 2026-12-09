import { describe, expect, it } from 'vitest'
import { parseIcs, parseIcsDate } from './ics-calendar'

describe('parseIcsDate', () => {
  it('interprets UTC timestamps as UTC', () => {
    expect(parseIcsDate('20260928T120000Z')?.toISOString()).toBe('2026-09-28T12:00:00.000Z')
  })

  it('supports explicit numeric offsets', () => {
    expect(parseIcsDate('20260928T120000-0300')?.toISOString()).toBe('2026-09-28T15:00:00.000Z')
  })

  it('rejects malformed timestamps', () => {
    expect(parseIcsDate('not-a-date')).toBeNull()
  })

  it.each(['20260231T120000Z', '20261301T120000Z', '20260928T246000Z', '20260928T126000Z', '20260928T120060Z'])(
    'rejects impossible calendar or clock values: %s',
    (value) => expect(parseIcsDate(value)).toBeNull(),
  )

  it('accepts date-only values without rolling invalid dates', () => {
    expect(parseIcsDate('20260228')?.getFullYear()).toBe(2026)
    expect(parseIcsDate('20260230')).toBeNull()
  })
})

describe('parseIcs', () => {
  it('drops events whose end precedes their start and defaults missing status', () => {
    const parsed = parseIcs([
      'BEGIN:VEVENT', 'UID:invalid-range', 'DTSTART:20260928T120000Z',
      'DTEND:20260928T110000Z', 'SUMMARY:Invalid', 'END:VEVENT',
      'BEGIN:VEVENT', 'UID:valid', 'DTSTART:20260928T090000Z',
      'DTEND:20260928T100000Z', 'SUMMARY:Valid', 'END:VEVENT',
    ].join('\\r\\n'))
    expect(parsed.map(event => event.uid)).toEqual(['valid'])
    expect(parsed[0].status).toBe('CONFIRMED')
  })

  it('parses and chronologically sorts events while normalizing status', () => {
    const parsed = parseIcs([
      'BEGIN:VCALENDAR',
      'BEGIN:VEVENT',
      'UID:later',
      'DTSTART:20260928T120000Z',
      'DTEND:20260928T130000Z',
      'SUMMARY:Later\\, class',
      'STATUS:CANCELLED',
      'END:VEVENT',
      'BEGIN:VEVENT',
      'UID:earlier',
      'DTSTART:20260928T090000Z',
      'DTEND:20260928T100000Z',
      'SUMMARY:Earlier',
      'END:VEVENT',
      'END:VCALENDAR',
    ].join('\r\n'))

    expect(parsed.map(event => event.uid)).toEqual(['earlier', 'later'])
    expect(parsed[1].summary).toBe('Later, class')
    expect(parsed[1].status).toBe('CANCELLED')
  })
})
