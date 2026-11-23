import type { HttpClient } from "../http.js";
import { requireData } from "../result.js";
import type { QuestionView } from "../types/question.js";

export class QuestionResource {
  constructor(private readonly http: HttpClient) {}

  async create(question: string) {
    return requireData(await this.http.apiw<QuestionView>("POST", "/question", { body: { question } }), "创建问题");
  }

  async get(uuid: string) {
    return requireData(await this.http.apiw<QuestionView>("GET", `/question/${encodeURIComponent(uuid)}`), "读取问题");
  }

  async answer(uuid: string, answer: string) {
    return requireData(await this.http.apiw<QuestionView>("PUT", `/question/${encodeURIComponent(uuid)}/answer`,
      { body: { answer } }), "提交回答");
  }
}
