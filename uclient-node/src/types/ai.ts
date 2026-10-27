export interface GenerateTextInput {
  accessId: string;
  prompt: string;
  maxOutputTokens: number;
}

export interface TextGenerationData {
  requestId: string;
  model: string | null;
  text: string;
  usage: {
    inputTokens: number | null;
    outputTokens: number | null;
    totalTokens: number | null;
  } | null;
  billingStatus: "NOT_SETTLED";
  finishReason: string | null;
}
