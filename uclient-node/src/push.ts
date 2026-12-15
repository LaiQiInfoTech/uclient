export type PushHandler = (type: string, data: unknown, id: string) => boolean | Promise<boolean>;

export class UserverPushConnection {
  private socket?: WebSocket;
  private reconnect?: ReturnType<typeof setTimeout>;

  constructor(
    private readonly origin: string,
    private readonly scope: string,
    private readonly authorization: string,
    private readonly handler: PushHandler,
  ) {}

  connect(): void {
    if (this.socket || this.reconnect) return;
    const url = new URL("/ws/userver/push", this.origin);
    url.protocol = url.protocol === "https:" ? "wss:" : "ws:";
    const socket = new WebSocket(url);
    this.socket = socket;
    socket.addEventListener("open", () => {
      socket.send(JSON.stringify({ scope: this.scope, authorization: this.authorization }));
    });
    socket.addEventListener("message", event => { void this.receive(socket, event.data); });
    socket.addEventListener("close", () => {
      if (this.socket !== socket) return;
      this.socket = undefined;
      this.reconnect = setTimeout(() => {
        this.reconnect = undefined;
        this.connect();
      }, 1_000);
      this.reconnect.unref();
    });
  }

  close(): void {
    clearTimeout(this.reconnect);
    this.reconnect = undefined;
    const socket = this.socket;
    this.socket = undefined;
    socket?.close();
  }

  private async receive(socket: WebSocket, text: unknown): Promise<void> {
    if (this.socket !== socket || typeof text !== "string") return;
    let frame: unknown;
    try {
      frame = JSON.parse(text);
    } catch {
      socket.close(1002);
      return;
    }
    if (!frame || typeof frame !== "object") return;
    if ("mode" in frame && frame.mode === "HTTP_CALLBACK") {
      this.close();
      return;
    }
    if (!("id" in frame && typeof frame.id === "string" && "type" in frame && typeof frame.type === "string" && "data" in frame)) return;
    let success = false;
    try {
      success = await this.handler(frame.type, frame.data, frame.id);
    } catch {
      success = false;
    }
    if (this.socket === socket && socket.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify({ id: frame.id, success }));
    }
  }
}
