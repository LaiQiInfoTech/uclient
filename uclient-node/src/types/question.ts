import type { OffsetDateTime } from "../result.js";

export interface QuestionView {
  uuid: string;
  question: string;
  answer: string | null;
  createdTime: OffsetDateTime;
  answeredTime: OffsetDateTime | null;
  answerUrl: string;
}
