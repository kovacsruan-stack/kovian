export type DemoBookingForConflict = {
  date: string;
  time: string;
  service: string;
  status: string;
};
export declare function normalizePhoneDigits(value: string): string;
export declare function isValidFutureBookingTime(date: string, time: string, today: string, now?: Date): boolean;
export declare function hasBookingConflict(
  date: string,
  time: string,
  duration: number,
  bookings: ReadonlyArray<DemoBookingForConflict>,
  durationFor: (serviceName: string) => number
): boolean;
export declare function isCsvFormulaLike(value: string | number | null | undefined): boolean;
