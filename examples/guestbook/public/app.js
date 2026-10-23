const state = {
  user: null,
  threads: [],
  detail: null,
  authMode: "login",
  page: 0,
  size: 10,
};

const elements = {
  who: document.querySelector("#who"),
  logout: document.querySelector("#logout"),
  showAuth: document.querySelector("#show-auth"),
  authPanel: document.querySelector("#auth-panel"),
  authForm: document.querySelector("#auth-form"),
  authError: document.querySelector("#auth-error"),
  usernameField: document.querySelector("#username-field"),
  nicknameField: document.querySelector("#nickname-field"),
  emailField: document.querySelector("#email-field"),
  compose: document.querySelector("#compose"),
  messageForm: document.querySelector("#message-form"),
  messageHint: document.querySelector("#message-hint"),
  listError: document.querySelector("#list-error"),
  threads: document.querySelector("#threads"),
  detail: document.querySelector("#detail"),
};

elements.showAuth.addEventListener("click", () => {
  elements.authPanel.hidden = false;
  elements.authForm.account.focus();
});

elements.logout.addEventListener("click", async () => {
  await request("/api/logout", { method: "POST" });
  state.user = null;
  state.detail = null;
  elements.detail.hidden = true;
  renderSession();
  await refreshThreads();
});

elements.authForm.addEventListener("submit", submitAuth);
elements.messageForm.addEventListener("submit", submitMessage);

for (const tab of document.querySelectorAll(".tabs button")) {
  tab.addEventListener("click", () => setAuthMode(tab.dataset.mode));
}

setAuthMode("login");
void boot();

async function boot() {
  await refreshSession();
  await refreshThreads();
}

async function refreshSession() {
  try {
    const data = await request("/api/session");
    state.user = data.user;
  } catch {
    state.user = null;
  }
  renderSession();
}

async function refreshThreads() {
  elements.listError.hidden = true;
  try {
    const data = await request(`/api/messages?page=${state.page}&size=${state.size}`);
    state.threads = data.items;
    renderThreads();
  } catch (error) {
    showError(elements.listError, error);
  }
}

function renderSession() {
  const user = state.user;
  elements.who.textContent = user ? user.nickname || user.username : "";
  elements.logout.hidden = !user;
  elements.showAuth.hidden = Boolean(user);
  elements.compose.hidden = !user;
  elements.messageHint.hidden = Boolean(user);
  if (user) {
    elements.authPanel.hidden = true;
    elements.authForm.reset();
  }
}

function setAuthMode(mode) {
  state.authMode = mode;
  for (const tab of document.querySelectorAll(".tabs button")) {
    tab.classList.toggle("active", tab.dataset.mode === mode);
  }
  const registering = mode === "register";
  elements.usernameField.hidden = !registering;
  elements.nicknameField.hidden = !registering;
  elements.emailField.hidden = !registering;
  elements.authForm.account.required = !registering;
  elements.authForm.username.required = registering;
  elements.authError.hidden = true;
}

async function submitAuth(event) {
  event.preventDefault();
  const form = elements.authForm;
  const registering = state.authMode === "register";
  const payload = registering
    ? {
        username: form.username.value.trim(),
        password: form.password.value,
        nickname: form.nickname.value.trim() || undefined,
        email: form.email.value.trim() || undefined,
      }
    : { account: form.account.value.trim(), password: form.password.value };
  try {
    const data = await request(registering ? "/api/register" : "/api/login", {
      method: "POST",
      body: payload,
    });
    state.user = data.user;
    elements.authPanel.hidden = true;
    elements.authError.hidden = true;
    form.reset();
    renderSession();
    await refreshThreads();
  } catch (error) {
    showError(elements.authError, error);
  }
}

async function submitMessage(event) {
  event.preventDefault();
  const form = elements.messageForm;
  const content = form.content.value.trim();
  if (!content) {
    return;
  }
  const button = form.querySelector("button[type=submit]");
  button.disabled = true;
  button.textContent = "发布中…";
  try {
    await request("/api/messages", {
      method: "POST",
      body: { title: form.title.value.trim() || undefined, content },
    });
    form.reset();
    await refreshThreads();
  } catch (error) {
    if (!(await handleUnauthorized(error))) {
      showError(elements.listError, error);
    }
  } finally {
    button.disabled = false;
    button.textContent = "发布留言";
  }
}

function renderThreads() {
  elements.threads.replaceChildren();
  if (state.threads.length === 0) {
    const empty = document.createElement("p");
    empty.className = "hint";
    empty.textContent = "还没有留言";
    elements.threads.append(empty);
    return;
  }
  for (const thread of state.threads) {
    const article = document.createElement("article");
    article.className = "thread";

    const header = document.createElement("header");
    const title = document.createElement("h2");
    title.textContent = thread.title;
    header.append(title);
    const open = document.createElement("button");
    open.type = "button";
    open.className = "ghost";
    open.textContent = thread.messageCount > 0 ? `查看 ${thread.messageCount} 条回复` : "回复";
    open.addEventListener("click", () => openThread(thread.uuid));
    header.append(open);

    const meta = document.createElement("div");
    meta.className = "meta";
    meta.append(span(thread.authorName || "匿名用户"), span(formatTime(thread.createdTime)));

    const content = document.createElement("p");
    content.className = "content";
    content.textContent = thread.content;

    article.append(header, meta, content);
    elements.threads.append(article);
  }
}

async function openThread(uuid) {
  elements.listError.hidden = true;
  try {
    const detail = await request(`/api/messages/${uuid}`);
    state.detail = detail;
    renderDetail();
    elements.detail.scrollIntoView({ behavior: "smooth", block: "start" });
  } catch (error) {
    showError(elements.listError, error);
  }
}

function renderDetail() {
  const detail = state.detail;
  elements.detail.replaceChildren();
  if (!detail) {
    elements.detail.hidden = true;
    return;
  }
  elements.detail.hidden = false;

  const back = document.createElement("button");
  back.type = "button";
  back.className = "ghost";
  back.textContent = "返回留言列表";
  back.addEventListener("click", () => {
    state.detail = null;
    elements.detail.hidden = true;
  });

  const title = document.createElement("h2");
  title.textContent = detail.thread.title;

  const meta = document.createElement("div");
  meta.className = "meta";
  meta.append(span(detail.thread.authorName || "匿名用户"), span(formatTime(detail.thread.createdTime)));

  const content = document.createElement("p");
  content.className = "content";
  content.textContent = detail.thread.content;

  const messages = document.createElement("div");
  messages.className = "messages";
  if (detail.messages.length === 0) {
    const empty = document.createElement("p");
    empty.className = "hint";
    empty.textContent = "还没有回复";
    messages.append(empty);
  }
  for (const message of detail.messages) {
    messages.append(renderMessage(message));
  }

  elements.detail.append(back, title, meta, content, messages, renderReplyForm());
}

function renderMessage(message) {
  const wrapper = document.createElement("article");
  wrapper.className = "message";

  const meta = document.createElement("div");
  meta.className = "meta";
  meta.append(span(message.authorName || "匿名用户"), span(formatTime(message.createdTime)));

  const content = document.createElement("p");
  content.className = "content";
  content.textContent = message.content;

  wrapper.append(meta, content);

  for (const image of message.images) {
    if (!image.url) {
      continue;
    }
    const img = document.createElement("img");
    img.src = image.url;
    img.alt = image.name;
    img.loading = "lazy";
    wrapper.append(img);
  }

  const like = document.createElement("button");
  like.type = "button";
  like.className = message.likedByViewer ? "like liked" : "like";
  like.textContent = (message.likedByViewer ? "已赞 " : "赞 ") + message.likeCount;
  like.addEventListener("click", () => toggleLike(message));
  wrapper.append(like);

  return wrapper;
}

function renderReplyForm() {
  if (!state.user) {
    const hint = document.createElement("p");
    hint.className = "hint";
    hint.textContent = "登录后可以回复";
    return hint;
  }

  const form = document.createElement("form");
  form.className = "reply";

  const textarea = document.createElement("textarea");
  textarea.name = "content";
  textarea.placeholder = "回复这条留言";
  textarea.maxLength = 5000;
  textarea.required = true;

  const row = document.createElement("div");
  row.className = "row";

  const file = document.createElement("input");
  file.type = "file";
  file.name = "image";
  file.accept = "image/png,image/jpeg,image/gif,image/webp";

  const preview = document.createElement("div");
  preview.className = "preview";

  file.addEventListener("change", () => {
    preview.replaceChildren();
    const selected = file.files?.[0];
    if (!selected) {
      return;
    }
    const img = document.createElement("img");
    img.src = URL.createObjectURL(selected);
    img.alt = selected.name;
    img.addEventListener("load", () => URL.revokeObjectURL(img.src), { once: true });
    preview.append(img, span(selected.name));
  });

  const submit = document.createElement("button");
  submit.type = "submit";
  submit.textContent = "回复";

  row.append(file, submit);

  const error = document.createElement("p");
  error.className = "error";
  error.hidden = true;

  form.append(textarea, row, preview, error);
  form.addEventListener("submit", (event) => submitReply(event, form, file, submit, error));

  return form;
}

async function submitReply(event, form, fileInput, button, errorNode) {
  event.preventDefault();
  const content = form.content.value.trim();
  if (!content) {
    return;
  }
  button.disabled = true;
  button.textContent = "发布中…";
  errorNode.hidden = true;
  try {
    let imageIds;
    const file = fileInput.files?.[0];
    if (file) {
      const upload = await uploadImage(file);
      imageIds = [upload.id];
    }
    await request(`/api/messages/${state.detail.thread.uuid}/replies`, {
      method: "POST",
      body: { content, imageIds },
    });
    await openThread(state.detail.thread.uuid);
    await refreshThreads();
  } catch (error) {
    if (!(await handleUnauthorized(error))) {
      showError(errorNode, error);
    }
  } finally {
    button.disabled = false;
    button.textContent = "回复";
  }
}

async function toggleLike(message) {
  try {
    const result = await request(`/api/messages/${state.detail.thread.uuid}/likes`, {
      method: "POST",
      body: { messageUuid: message.uuid, liked: !message.likedByViewer },
    });
    message.likedByViewer = result.liked;
    message.likeCount = result.likeCount;
    renderDetail();
  } catch (error) {
    if (!(await handleUnauthorized(error))) {
      showError(elements.listError, error);
    }
  }
}

async function uploadImage(file) {
  const response = await fetch(`/api/upload?filename=${encodeURIComponent(file.name)}`, {
    method: "POST",
    headers: { "Content-Type": file.type },
    body: file,
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.error || "上传失败");
  }
  return data;
}

async function request(path, options = {}) {
  const init = { method: options.method || "GET", headers: {} };
  if (options.body !== undefined) {
    init.headers["Content-Type"] = "application/json";
    init.body = JSON.stringify(options.body);
  }
  const response = await fetch(path, init);
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.error || "请求失败");
  }
  return data;
}

async function handleUnauthorized(error) {
  if (error.message !== "请先登录") {
    return false;
  }
  state.user = null;
  renderSession();
  elements.authPanel.hidden = false;
  return true;
}

function showError(node, error) {
  node.textContent = error instanceof Error ? error.message : "请求失败";
  node.hidden = false;
}

function span(text) {
  const node = document.createElement("span");
  node.textContent = text;
  return node;
}

function formatTime(value) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return "";
  }
  return date.toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}
