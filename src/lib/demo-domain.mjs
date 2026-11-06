/** Pure domain rules shared by the local demo UI and its Node tests, including runtime email validation. */
function parseCalendarDate(value) {
  if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return null;
  const [year, month, day] = value.split("-").map(Number);
  const parsed = new Date(0);
  parsed.setUTCHours(0, 0, 0, 0);
  parsed.setUTCFullYear(year, month - 1, day);
  if (parsed.getUTCFullYear() !== year || parsed.getUTCMonth() !== month - 1 || parsed.getUTCDate() !== day) return null;
  return Math.floor(parsed.getTime() / 60000);
}

export function parseCalendarDate(value) {
  if (typeof value !== "string" || !/^\\d{4}-\\d{2}-\\d{2}$/.test(value)) return null;
  const [year, month, day] = value.split("-").map(Number);
  const parsed = new Date(0);
  parsed.setUTCHours(0, 0, 0, 0);
  parsed.setUTCFullYear(year, month - 1, day);
  if (parsed.getUTCFullYear() !== year || parsed.getUTCMonth() !== month - 1 || parsed.getUTCDate() !== day) return null;
  return Math.floor(parsed.getTime() / 60000);
}

function parseClockTime(value) {
  if (typeof value !== "string" || !/^\d{2}:\d{2}$/.test(value)) return null;
  const [hours, minutes] = value.split(":").map(Number);
  if (hours > 23 || minutes > 59) return null;
  return hours * 60 + minutes;
}

export function isValidEmailAddress(value) {
  const email = String(value ?? "").trim();
  if (!email) return true;
  if (email.length > 320) return false;
  return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email);
}

export function normalizePhoneDigits(value) {
  return String(value ?? "").split("").filter((char) => char >= "0" && char <= "9").join("");
}

export function isValidFutureBookingTime(date, time, today, now = new Date()) {
  const dateMinutes = parseCalendarDate(date);
  const todayMinutes = parseCalendarDate(today);
  const clockMinutes = parseClockTime(time);
  if (dateMinutes === null || todayMinutes === null || dateMinutes < todayMinutes || clockMinutes === null) return false;
  if (dateMinutes === todayMinutes && clockMinutes <= now.getHours() * 60 + now.getMinutes()) return false;
  return true;
}

export function hasBookingConflict(date, time, duration, bookings, durationFor) {
  const candidateDate = parseCalendarDate(date);
  const candidateTime = parseClockTime(time);
  if (candidateDate === null || candidateTime === null || !Number.isInteger(duration) || duration <= 0
      || !Array.isArray(bookings) || typeof durationFor !== "function") return true;
  const candidateStart = candidateDate + candidateTime;
  const candidateEnd = candidateStart + duration;
  return bookings.some((booking) => {
    if (!booking || booking.status === "Cancelado") return false;
    const existingDate = parseCalendarDate(booking.date);
    if (existingDate === null) return booking.date === date;
    const existingTime = parseClockTime(booking.time);
    const existingDuration = Number(durationFor(booking.service));
    // Unknown active booking data fails closed instead of risking a double booking.
    if (existingTime === null || !Number.isInteger(existingDuration) || existingDuration <= 0) {
      return existingDate >= candidateDate && existingDate <= candidateEnd;
    }
    const existingStart = existingDate + existingTime;
    const existingEnd = existingStart + existingDuration;
    return candidateStart < existingEnd && existingStart < candidateEnd;
  });
}

export function isCsvFormulaLike(value) {
  const raw = String(value ?? "");
  const trimmed = raw.trimStart();
  return ["=", "+", "-", "@"].some((prefix) => trimmed.startsWith(prefix)) || raw.startsWith("\t") || raw.startsWith("\r");
}
