import test from "node:test";
import assert from "node:assert/strict";
import {
  hasBookingConflict,
  isCsvFormulaLike,
  isValidEmailAddress,
  isValidFutureBookingTime,
  normalizePhoneDigits,
  parseCalendarDate,
} from "../src/lib/demo-domain.mjs";

test("booking time validation rejects malformed, past-date, and elapsed same-day times", () => {
  const now = new Date(2026, 9, 13, 14, 30);
  assert.equal(isValidFutureBookingTime("2026-10-13", "14:30", "2026-10-13", now), false);
  assert.equal(isValidFutureBookingTime("2026-10-12", "15:00", "2026-10-13", now), false);
  assert.equal(isValidFutureBookingTime("2026-10-13", "25:00", "2026-10-13", now), false);
  assert.equal(isValidFutureBookingTime("2026-10-13", "9:05", "2026-10-13", now), false);
  assert.equal(isValidFutureBookingTime("2026-02-30", "14:31", "2026-02-01", now), false);
  assert.equal(isValidFutureBookingTime("2026-2-03", "14:31", "2026-02-01", now), false);
  assert.equal(isValidFutureBookingTime("2026-10-13", "14:31", "2026-10-13", now), true);
  assert.equal(isValidFutureBookingTime("2026-10-14", "09:00", "2026-10-13", now), true);
});

test("booking overlap uses service durations and cancelled bookings release the slot", () => {
  const bookings = [
    { date: "2026-10-14", time: "10:00", service: "Long", status: "Confirmado" },
    { date: "2026-10-14", time: "11:00", service: "Cancelled", status: "Cancelado" },
  ];
  const durationFor = (name) => name === "Long" ? 60 : 30;
  assert.equal(hasBookingConflict("2026-10-14", "10:45", 30, bookings, durationFor), true);
  assert.equal(hasBookingConflict("2026-10-14", "11:00", 30, bookings, durationFor), false);
  assert.equal(hasBookingConflict("2026-10-14", "12:00", 30, bookings, durationFor), false);
  assert.equal(hasBookingConflict("2026-10-14", "9:00", 30, bookings, durationFor), true);
  assert.equal(hasBookingConflict("2026-10-14", "12:00", 0, bookings, durationFor), true);
  assert.equal(hasBookingConflict("2026-10-14", "12:00", 30, [
    { date: "2026-10-14", time: "unknown", service: "Long", status: "Confirmado" },
  ], durationFor), true);
  assert.equal(hasBookingConflict("2026-10-14", "12:00", 30, [
    { date: "2026-10-14", time: "unknown", service: "Long", status: "Cancelado" },
  ], durationFor), false);
  assert.equal(hasBookingConflict("2026-02-30", "12:00", 30, [], durationFor), true);
  assert.equal(hasBookingConflict("2026-10-14", "23:30", 60, [
    { date: "2026-10-15", time: "00:00", service: "Long", status: "Confirmado" },
  ], durationFor), true, "a booking that crosses midnight must detect next-day overlap");
  assert.equal(hasBookingConflict("2026-10-14", "23:00", 30, [
    { date: "2026-10-15", time: "00:00", service: "Long", status: "Confirmado" },
  ], durationFor), false, "adjacent non-overlapping intervals remain bookable");
});

test("phone normalization keeps digits only", () => {
  assert.equal(normalizePhoneDigits("(31) 99842-7110"), "31998427110");
  assert.equal(normalizePhoneDigits(""), "");
});

test("CSV formula detection catches spreadsheet operators after leading whitespace", () => {
  assert.equal(isCsvFormulaLike("  =1+1"), true);
  assert.equal(isCsvFormulaLike("+SUM(A1:A2)"), true);
  assert.equal(isCsvFormulaLike("-12"), true);
  assert.equal(isCsvFormulaLike("@cmd"), true);
  assert.equal(isCsvFormulaLike("texto"), false);
});

test("customer email validation accepts optional blank values and rejects malformed or oversized addresses", () => {
  assert.equal(isValidEmailAddress(""), true);
  assert.equal(isValidEmailAddress("  "), true);
  assert.equal(isValidEmailAddress("ruan@example.com"), true);
  assert.equal(isValidEmailAddress("ruan+studio@example.com"), true);
  assert.equal(isValidEmailAddress("invalid-email"), false);
  assert.equal(isValidEmailAddress("ruan@localhost"), false);
  assert.equal(isValidEmailAddress("ruan @example.com"), false);
  assert.equal(isValidEmailAddress("a".repeat(309) + "@example.com"), false);
});

test("calendar date parser rejects impossible dates and accepts valid leap days", () => {
  assert.equal(parseCalendarDate("2024-02-29") !== null, true);
  assert.equal(parseCalendarDate("2026-02-29"), null);
  assert.equal(parseCalendarDate("2026-13-01"), null);
  assert.equal(parseCalendarDate("2026-04-31"), null);
  assert.equal(parseCalendarDate("2026-04-30") !== null, true);
  assert.equal(parseCalendarDate(""), null);
});
