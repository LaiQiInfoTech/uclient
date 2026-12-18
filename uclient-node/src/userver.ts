import { authorizeAccess, userverTokenAudience, verifyAccessToken } from "./access-token.js";
import { AuthStatus, Role } from "./types/enums.js";
import type { AccessAuth, LoginData } from "./types/user.js";
import { UserverError } from "./result.js";
import { Uinbox, Ufile, Uquestion, Uarticle, Upayment, Urefund, Umailbox } from "./entities.js";
import type { ArticleInput } from "./types/article.js";
import type { CreatePayment, CreateRefund } from "./types/payment.js";
import { Uthread } from "./uthread.js";
import { unwrap } from "./result.js";
import type { CreateUThread } from "./types/thread.js";
import type { UserverOptions } from "./config.js";
import { UserverConfig } from "./config.js";
import { HttpClient } from "./http.js";
import { AdminResource } from "./resources/admin.js";
import { AgentResource } from "./resources/agent.js";
import { CallbackResource, type UserverListener } from "./resources/callback.js";
import { FileResource } from "./resources/file.js";
import { EventLogResource, HttpContentLogResource, TrackingResource } from "./resources/log.js";
import { MailResource } from "./resources/mail.js";
import { MailboxResource } from "./resources/mailbox.js";
import { ModerationResource } from "./resources/moderation.js";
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
import { ShortLinkResource } from "./resources/short-link.js";

export interface QrCodeOptions {
  style?: "a1" | "a2";
  background?: "opaque" | "transparent";
}

export class Userver {
  readonly config: UserverConfig;
  readonly user: UserResource;
  readonly file: FileResource;
  readonly mail: MailResource;
  readonly mailbox: MailboxResource;
  readonly moderation: ModerationResource;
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
  readonly shortLink: ShortLinkResource;

  on<T = unknown>(type: string, listener: UserverListener<T>): () => void {
    return this.callback.on(type, listener);
  }

  login(input: LoginData) {
    return this.user.login(input);
  }

  qrCodeUrl(content: string, options: QrCodeOptions = {}): string {
    if (!content.trim()) throw new TypeError("QR code content is required");
    const url = new URL("/api/qrcode.png", this.config.origin);
    url.searchParams.set("content", content);
    url.searchParams.set("style", options.style ?? "a2");
    if (options.background !== undefined) url.searchParams.set("background", options.background);
    return url.toString();
  }

  async generateQrCode(content: string, options?: QrCodeOptions): Promise<Uint8Array> {
    const response = await this.config.fetch(this.qrCodeUrl(content, options), {
      headers: { Accept: "image/png" },
      signal: AbortSignal.timeout(this.config.timeoutMs),
    });
    if (!response.ok) {
      throw new UserverError(String(response.status), response.statusText || "QR code generation failed");
    }
    const contentType = response.headers.get("content-type")?.split(";", 1)[0]?.trim().toLowerCase();
    if (contentType !== "image/png") {
      throw new UserverError("INVALID_RESPONSE", "Expected a PNG response");
    }
    return new Uint8Array(await response.arrayBuffer());
  }

  authenticate(authorization: string | null, role: Role): AccessAuth {
    const token = authorization?.trim();
    let auth: AccessAuth = { accessId: "", roles: [Role.ANONYMOUS], status: AuthStatus.NORMAL };
    if (token) {
      const secret = this.config.userTokenSecret;
      if (!secret) throw new Error("Website signing secret is required");
      auth = verifyAccessToken(token.replace(/^Bearer +/i, ""), {
        secret, audience: userverTokenAudience(this.config.website.uuid),
      });
    }
    const result = authorizeAccess(auth, role);
    if (result !== "PASS") throw new UserverError(result, "Website authorization failed");
    return auth;
  }

  inbox(accessId: string, channel: string): Uinbox {
    return new Uinbox(this.notification, accessId, channel);
  }

  async resolveUfiles(accessId: string, ids: number[]): Promise<Ufile[]> {
    return unwrap(await this.file.resolve(accessId, ids)).map(file => new Ufile(this.file, file));
  }

  uquestion(uuid: string): Uquestion {
    return new Uquestion(this.question, uuid);
  }

  async createUquestion(question: string): Promise<Uquestion> {
    return this.uquestion(unwrap(await this.question.create(question)).uuid);
  }

  uarticle(uuid: string): Uarticle {
    return new Uarticle(this.article, uuid);
  }

  async createUarticle(input: ArticleInput): Promise<Uarticle> {
    return this.uarticle(unwrap(await this.article.save(null, input)).uuid);
  }

  upayment(uuid: string): Upayment {
    return new Upayment(this.payment, uuid);
  }

  async createUpayment(input: CreatePayment): Promise<Upayment> {
    return this.upayment(unwrap(await this.payment.create(input)).uuid);
  }

  urefund(requestId: string): Urefund {
    return new Urefund(this.payment, requestId);
  }

  async createUrefund(input: CreateRefund): Promise<Urefund> {
    return this.urefund(unwrap(await this.payment.refund(input)).requestId);
  }

  umailbox(id: number): Umailbox {
    return new Umailbox(this.mailbox, id);
  }

  async createUthread(input: CreateUThread): Promise<Uthread> {
    return this.uthread(unwrap(await this.thread.create(input)).uuid);
  }

  uthread(uuid: string): Uthread {
    return new Uthread(this.thread, uuid);
  }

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
    this.moderation = new ModerationResource(http, this.callback);
    this.admin = new AdminResource(http);
    this.key = new ApiKeyResource(http);
    this.shortLink = new ShortLinkResource(http);
  }

  createShortLink(targetUrl: string) {
    return this.shortLink.create(targetUrl);
  }
}
