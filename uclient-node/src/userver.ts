import type { UserverOptions } from "./config.js";
import { UserverConfig } from "./config.js";
import { HttpClient } from "./http.js";
import { AdminResource } from "./resources/admin.js";
import { AgentResource } from "./resources/agent.js";
import { CallbackResource } from "./resources/callback.js";
import { FileResource } from "./resources/file.js";
import { EventLogResource, HttpContentLogResource, TrackingResource } from "./resources/log.js";
import { MailResource } from "./resources/mail.js";
import { MailboxResource } from "./resources/mailbox.js";
import { NotificationResource } from "./resources/notification.js";
import { PaymentResource } from "./resources/payment.js";
import { RssResource } from "./resources/rss.js";
import { ThreadResource } from "./resources/thread.js";
import { UserResource } from "./resources/user.js";
import { WalletResource } from "./resources/wallet.js";
import { AiResource } from "./resources/ai.js";
import { QuestionResource } from "./resources/question.js";
import { ArticleResource } from "./resources/article.js";
import { ApiKeyResource } from "./resources/key.js";

export class Userver {
  readonly config: UserverConfig;
  readonly user: UserResource;
  readonly file: FileResource;
  readonly mail: MailResource;
  readonly mailbox: MailboxResource;
  readonly notification: NotificationResource;
  readonly thread: ThreadResource;
  readonly payment: PaymentResource;
  readonly wallet: WalletResource;
  readonly ai: AiResource;
  readonly question: QuestionResource;
  readonly article: ArticleResource;
  readonly rss: RssResource;
  readonly agent: AgentResource;
  readonly eventLog: EventLogResource;
  readonly httpContentLog: HttpContentLogResource;
  readonly tracking: TrackingResource;
  readonly callback: CallbackResource;
  readonly admin: AdminResource;
  readonly key: ApiKeyResource;

  constructor(options: UserverOptions | UserverConfig) {
    this.config = options instanceof UserverConfig ? options : new UserverConfig(options);
    const http = new HttpClient(this.config);
    this.user = new UserResource(http);
    this.file = new FileResource(http);
    this.mail = new MailResource(http);
    this.mailbox = new MailboxResource(http);
    this.notification = new NotificationResource(http);
    this.thread = new ThreadResource(http);
    this.payment = new PaymentResource(http, this.config);
    this.wallet = new WalletResource(http);
    this.ai = new AiResource(http);
    this.question = new QuestionResource(http);
    this.article = new ArticleResource(http);
    this.rss = new RssResource(http);
    this.agent = new AgentResource(http);
    this.eventLog = new EventLogResource(http);
    this.httpContentLog = new HttpContentLogResource(http);
    this.tracking = new TrackingResource(http);
    this.callback = new CallbackResource(this.config);
    this.admin = new AdminResource(http);
    this.key = new ApiKeyResource(http);
  }
}
