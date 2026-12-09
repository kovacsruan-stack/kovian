export type OperationalCalendarView = "day" | "week" | "month";

export type OperationalTimelineBooking = {
  startsAt: string;
};

/**
 * Keeps the familiar 07:00–20:00 grid while expanding it when real bookings
 * exist outside that window. Hours are derived in the workspace timezone.
 */
export function getOperationalTimelineHours(
  bookings: readonly OperationalTimelineBooking[],
  dayKeys: readonly string[],
  timeZone: string,
): number[] {
  const selectedDays = new Set(dayKeys);
  let earliest = 7;
  let latest = 20;
  let formatter: Intl.DateTimeFormat;
  try {
    formatter = new Intl.DateTimeFormat("en-GB", {
      timeZone: timeZone.trim() || "UTC",
      hour: "2-digit",
      hourCycle: "h23",
    });
  } catch (cause) {
    if (cause instanceof RangeError) {
      return Array.from({ length: 14 }, (_, index) => index + 7);
    }
    throw cause;
  }

  for (const booking of bookings) {
    const instant = new Date(booking.startsAt);
    if (!Number.isFinite(instant.getTime())) continue;
    const dateKey = getCalendarDateInTimeZone(instant, timeZone);
    if (!selectedDays.has(dateKey)) continue;
    const hourPart = formatter.formatToParts(instant).find((part) => part.type === "hour")?.value;
    const hour = Number(hourPart);
    if (!Number.isInteger(hour) || hour < 0 || hour > 23) continue;
    earliest = Math.min(earliest, hour);
    latest = Math.max(latest, hour);
  }

  return Array.from({ length: latest - earliest + 1 }, (_, index) => earliest + index);
}

function parseDateKey(value: string): Date {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!match) throw new Error("Data inválida para o calendário.");
  const [, year, month, day] = match;
  const result = new Date(Date.UTC(Number(year), Number(month) - 1, Number(day)));
  if (
    result.getUTCFullYear() !== Number(year) ||
    result.getUTCMonth() !== Number(month) - 1 ||
    result.getUTCDate() !== Number(day)
  ) {
    throw new Error("Data inválida para o calendário.");
  }
  return result;
}

function toDateKey(value: Date): string {
  return [
    value.getUTCFullYear(),
    String(value.getUTCMonth() + 1).padStart(2, "0"),
    String(value.getUTCDate()).padStart(2, "0"),
  ].join("-");
}

function addDays(value: string, days: number): string {
  const date = parseDateKey(value);
  date.setUTCDate(date.getUTCDate() + days);
  return toDateKey(date);
}

function startOfWeek(value: string): string {
  const date = parseDateKey(value);
  const mondayOffset = (date.getUTCDay() + 6) % 7;
  date.setUTCDate(date.getUTCDate() - mondayOffset);
  return toDateKey(date);
}

function localMidnightToIso(date: string, timeZone: string): string {
  const [year, month, day] = date.split("-").map(Number);
  const desiredWallClock = Date.UTC(year, month - 1, day, 0, 0, 0);
  let candidate = desiredWallClock;
  const formatter = new Intl.DateTimeFormat("en-CA", {
    timeZone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hourCycle: "h23",
  });

  for (let attempt = 0; attempt < 5; attempt += 1) {
    const parts = formatter.formatToParts(new Date(candidate));
    const value = (type: string) => Number(parts.find((part) => part.type === type)?.value ?? "0");
    const observedWallClock = Date.UTC(
      value("year"),
      value("month") - 1,
      value("day"),
      value("hour"),
      value("minute"),
      value("second"),
    );
    const difference = desiredWallClock - observedWallClock;
    candidate += difference;
    if (difference === 0) break;
  }

  const result = new Date(candidate);
  if (!Number.isFinite(result.getTime())) throw new Error("Não foi possível calcular o intervalo do calendário.");
  return result.toISOString();
}

export function getOperationalCalendarRange(
  selectedDate: string,
  view: OperationalCalendarView,
  timeZone: string,
): { from: string; to: string } {
  parseDateKey(selectedDate);
  const safeTimeZone = timeZone.trim() || "UTC";
  let firstDay: string;
  let dayAfterLast: string;

  if (view === "day") {
    firstDay = selectedDate;
    dayAfterLast = addDays(selectedDate, 1);
  } else if (view === "week") {
    firstDay = startOfWeek(selectedDate);
    dayAfterLast = addDays(firstDay, 7);
  } else {
    const firstOfMonth = selectedDate.slice(0, 7) + "-01";
    const nextMonth = parseDateKey(firstOfMonth);
    nextMonth.setUTCMonth(nextMonth.getUTCMonth() + 1);
    firstDay = firstOfMonth;
    dayAfterLast = toDateKey(nextMonth);
  }

  try {
    return {
      from: localMidnightToIso(firstDay, safeTimeZone),
      to: localMidnightToIso(dayAfterLast, safeTimeZone),
    };
  } catch (cause) {
    if (cause instanceof RangeError) throw new Error(`Fuso horário inválido: ${safeTimeZone}`);
    throw cause;
  }
}


export function shiftOperationalCalendarDate(
  selectedDate: string,
  view: OperationalCalendarView,
  direction: -1 | 1,
): string {
  const date = parseDateKey(selectedDate);
  if (view === "day") date.setUTCDate(date.getUTCDate() + direction);
  else if (view === "week") date.setUTCDate(date.getUTCDate() + direction * 7);
  else {
    const originalDay = date.getUTCDate();
    date.setUTCDate(1);
    date.setUTCMonth(date.getUTCMonth() + direction);
    const lastDayOfTargetMonth = new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth() + 1, 0)).getUTCDate();
    date.setUTCDate(Math.min(originalDay, lastDayOfTargetMonth));
  }
  return toDateKey(date);
}

export function getCalendarDateInTimeZone(now: Date, timeZone: string): string {
  if (!Number.isFinite(now.getTime())) throw new Error("Data atual inválida para o calendário.");
  try {
    const parts = new Intl.DateTimeFormat("en-CA", {
      timeZone: timeZone.trim() || "UTC",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).formatToParts(now);
    const value = (type: string) => parts.find((part) => part.type === type)?.value ?? "";
    return `${value("year")}-${value("month")}-${value("day")}`;
  } catch (cause) {
    if (cause instanceof RangeError) throw new Error(`Fuso horário inválido: ${timeZone}`);
    throw cause;
  }
}
