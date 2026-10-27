import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { requireData } from "../result.js";
import type { GenerateTextInput, TextGenerationData } from "../types/ai.js";

export class AiResource {
  constructor(private readonly http: HttpClient) {}

  generateText(input: GenerateTextInput): Promise<Result<TextGenerationData>> {
    return this.http
      .apiw<TextGenerationData>("POST", "/ai/text", { body: input })
      .then((response) => requireData(response, "文本生成"));
  }
}
