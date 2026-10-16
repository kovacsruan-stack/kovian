import { requiredString, optionalString, enumValue, createId, isoDate } from "../shared.js";
export function createCampaign(input) {
  return { id: input.id ?? createId("campaign"), name: requiredString(input.name, "name", 160), channel: enumValue(input.channel, ["email","social","search","referral","event","other"], "channel"), status: enumValue(input.status ?? "draft", ["draft","scheduled","active","paused","completed"], "status"), startsOn: input.startsOn ? isoDate(input.startsOn, "startsOn") : null, endsOn: input.endsOn ? isoDate(input.endsOn, "endsOn") : null, objective: requiredString(input.objective, "objective", 300), audience: optionalString(input.audience, "audience", 300) };
}
export function campaignMetrics({ spendMinor, attributedRevenueMinor, conversions }) {
  for (const [key,value] of Object.entries({spendMinor,attributedRevenueMinor,conversions})) if (!Number.isSafeInteger(value) || value < 0) throw new Error(`${key} must be a non-negative integer.`);
  return { spendMinor, attributedRevenueMinor, conversions, roi: spendMinor === 0 ? null : (attributedRevenueMinor - spendMinor) / spendMinor, costPerConversionMinor: conversions === 0 ? null : Math.round(spendMinor / conversions) };
}
