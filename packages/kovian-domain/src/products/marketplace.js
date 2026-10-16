import { requiredString, enumValue, createId } from "../shared.js";
export function createListing(input) {
  if (!Number.isSafeInteger(input.priceMinor) || input.priceMinor < 0) throw new Error("priceMinor must be a non-negative integer.");
  return { id: input.id ?? createId("listing"), sellerId: requiredString(input.sellerId, "sellerId", 200), title: requiredString(input.title, "title", 180), description: requiredString(input.description, "description", 3000), priceMinor: input.priceMinor, status: enumValue(input.status ?? "draft", ["draft","published","paused","removed"], "status") };
}
