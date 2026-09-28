import { requiredString, enumValue, createId, isoDate } from "../shared.js";
export function createPost(input) {
  return { id: input.id ?? createId("post"), accountId: requiredString(input.accountId, "accountId", 200), text: requiredString(input.text, "text", 5000), platform: enumValue(input.platform, ["instagram","facebook","linkedin","x","tiktok","youtube","other"], "platform"), status: enumValue(input.status ?? "draft", ["draft","scheduled","published","failed","cancelled"], "status"), scheduledFor: input.scheduledFor ?? null, campaignId: input.campaignId ?? null };
}
export function validateSchedule(post) {
  if (post.status === "scheduled" && (!post.scheduledFor || Number.isNaN(Date.parse(post.scheduledFor)))) throw new Error("A scheduled post needs a valid scheduledFor timestamp.");
  return post;
}
