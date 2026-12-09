export type VoiceSessionStatus = "created" | "listening" | "thinking" | "speaking" | "interrupted" | "closed";

export interface VoiceSession {
  id: string;
  workspaceId: string;
  projectId?: string;
  userId: string;
  status: VoiceSessionStatus;
  locale: string;
  transcriptRetention: "none" | "session" | "durable";
  createdAt: string;
  updatedAt: string;
}

export interface VoiceProvider {
  id: string;
  supportsStreamingInput: boolean;
  supportsStreamingOutput: boolean;
  supportedLocales: string[];
  transcribe(audio: AsyncIterable<Uint8Array>, locale: string): AsyncIterable<string>;
  synthesize(text: string, locale: string): AsyncIterable<Uint8Array>;
}
