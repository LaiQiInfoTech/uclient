import { atobPolyfill, btou } from "js-base64";
import { createRuntime, requestHeaders, URL } from "./runtime.js";
import { createUserverTracker } from "./tracking.js";
import { getUserverDeviceId } from "./device.js";
import { createNotificationBinding } from "./notifications.js";
import { createShellLogin } from "./shell-login.js";

const LOGOUT_CALLBACK_PARAMETER = "logout";

export async function connectUserverAuth(input) {
  const runtime = createRuntime(input);
  const root = runtime.browser;
  if (!runtime.origin) throw new Error("baseUrl is required outside a browser");
  const callbackUrl = root ? new URL(root.location.href) : null;
  const hasLoginCallback = callbackUrl?.searchParams.has("access_token");
  let handledLogoutCallback = false;
  try {
    const settings = input && typeof input === "object" ? input : {};
    const site = requireText(settings.site, "site");
    const appBasePath = requireLocalPath(settings.appBasePath, "appBasePath", runtime.origin);
    const afterLogin = requireAppUrl(
      settings.afterLogin || appBasePath + "/",
      appBasePath,
      "afterLogin", runtime.origin,
    );
    const afterLogout = requireAppUrl(
      settings.afterLogout || afterLogin,
      appBasePath,
      "afterLogout", runtime.origin,
    );
    const bootstrapPath =
      settings.bootstrapPath ||
      (site === "nfirco"
        ? "/api/userver/auth-bootstrap"
        : "/api/" + encodeURIComponent(site) + "/userver/auth-bootstrap");
    let fetcher = runtime.fetch;
    if (settings.checkResponse) {
      fetcher = async (request, init) => {
        const response = await runtime.fetch(request, init);
        await settings.checkResponse(response.status, request, response);
        return response;
      };
    }
    const response = await fetcher(bootstrapPath, {
      headers: { Accept: "application/json" },
    });
    const body = await response.json();
    if (
      !response.ok ||
      !body ||
      body.isf ||
      !body.data ||
      !body.data.websiteId ||
      !body.data.userverOrigin
    ) {
      throw new Error(
        body && body.msg
          ? body.msg
          : site + " authentication config is unavailable",
      );
    }

    const callbackPath = appBasePath === "/" ? "/" : appBasePath + "/";
    const callback = new URL(callbackPath, runtime.origin);
    const destination = loginDestination(afterLogin, runtime.origin);
    callback.searchParams.set("redirect", destination.pathname + destination.search + destination.hash);
    const auth = createUserverAuth({
      runtime: fetcher === runtime.fetch ? runtime : { ...runtime, fetch: fetcher },
      loginPage: settings.loginPage,
      websiteId: body.data.websiteId,
      userverOrigin: body.data.userverOrigin,
      redirect: callback.toString(),
      afterLogout: afterLogout,
      tokenHeader: settings.tokenHeader,
      expirationWindow: settings.expirationWindow,
      webShellBrowserLogin: settings.webShellBrowserLogin,
      notificationDevicePath: body.data.notificationDevicePath,
      notificationApplication: settings.notificationApplication,
      notificationChannels: settings.notificationChannels,
    });
    const result = await auth.start();
    handledLogoutCallback = result.handled && callbackUrl?.searchParams.get(LOGOUT_CALLBACK_PARAMETER) === "1";
    if (result.handled && result.redirect) {
      requireAppUrl(result.redirect, appBasePath, "callback redirect", runtime.origin);
    }
    const tracker = createUserverTracker({
      trackPath: body.data.trackPath,
      fetch: fetcher,
    });
    return Object.freeze({
      auth: auth,
      result: result,
      bootstrap: body.data,
      track: tracker.track,
    });
  } finally {
    if ((hasLoginCallback || handledLogoutCallback) && root.history && root.history.replaceState) {
      const cleanUrl = new URL(root.location.href);
      if (hasLoginCallback) {
        cleanUrl.searchParams.delete("access_token");
        cleanUrl.searchParams.delete("user_info");
        cleanUrl.searchParams.delete("redirect");
      }
      if (handledLogoutCallback) cleanUrl.searchParams.delete(LOGOUT_CALLBACK_PARAMETER);
      root.history.replaceState(root.history.state, "", cleanUrl.toString());
    }
  }
}

export function createUserverAuth(input) {
  const runtime = input?.runtime || createRuntime(input);
  const root = runtime.browser;
  const config = normalizeConfig(input, runtime);
  const changeListeners = new Set();
  const eventListeners = new Set();
  const tokenKey = `userver:${config.websiteId}:access_token`;
  const infoKey = `userver:${config.websiteId}:info`;
  let loginStarted = false;
  const notificationBinding = createNotificationBinding({
    root, path: config.notificationDevicePath, application: config.notificationApplication, channels: config.notificationChannels,
    tokenHeader: config.tokenHeader, fetch: config.fetch,
    credentials: () => {
      const token = getAccessToken();
      const payload = token && decodeJwtPayload(token);
      if (!payload?.accessId || typeof payload.exp !== "number" || payload.exp * 1000 <= Date.now()) return null;
      return { token, owner: payload.accessId };
    },
  });

  function getAccessToken() {
    return normalizeText(runtime.storage.getItem(tokenKey));
  }

  function getUserInfo() {
    const raw = runtime.storage.getItem(infoKey);
    if (!raw) {
      return null;
    }
    try {
      const value = JSON.parse(raw);
      return value && typeof value === "object" ? value : null;
    } catch (error) {
      runtime.storage.removeItem(infoKey);
      return null;
    }
  }

  function setCredentials(token, userInfo) {
    runtime.storage.setItem(tokenKey, token);
    if (userInfo) {
      runtime.storage.setItem(infoKey, JSON.stringify(userInfo));
    } else {
      runtime.storage.removeItem(infoKey);
    }
    emit();
  }

  function setAccessToken(token) {
    runtime.storage.setItem(tokenKey, token);
    emit();
  }

  function clear() {
    runtime.storage.removeItem(tokenKey);
    runtime.storage.removeItem(infoKey);
    emit();
  }

  function checkTokenStatus() {
    const token = getAccessToken();
    if (!token) {
      return "unauthenticated";
    }
    const payload = decodeJwtPayload(token);
    if (!payload || typeof payload.exp !== "number") {
      return "invalid";
    }
    const expiresAt = payload.exp * 1000;
    if (Date.now() >= expiresAt) {
      return "expired";
    }
    if (expiresAt - Date.now() <= config.expirationWindow) {
      return "aboutToExpire";
    }
    return "valid";
  }

  function getState() {
    const token = getAccessToken();
    return {
      accessId: token ? decodeJwtPayload(token)?.accessId || null : null,
      info: getUserInfo(),
      status: checkTokenStatus(),
    };
  }

  async function authenticatedFetch(input, request) {
    const init = Object.assign({}, request || {});
    if ((init.credentials ?? input?.credentials) === "omit") {
      return config.fetch(input, init);
    }
    const target = input?.url || String(input);
    if (new URL(target, runtime.origin).origin !== runtime.origin) {
      return config.fetch(input, init);
    }
    const headers = requestHeaders(init.headers || input?.headers);
    const requestToken = getAccessToken();
    const status = checkTokenStatus();
    if (status === "invalid" || status === "expired") {
      startLogin();
      throw Object.assign(new Error("登录已失效，请重新登录"), { code: "needLogin" });
    }
    let deviceId = null;
    try {
      if (root) deviceId = await getUserverDeviceId();
    } catch {
      deviceId = null;
    }
    if (deviceId) {
      headers["userver-device-id"] = deviceId;
    }
    if (requestToken) {
      headers[config.tokenHeader.toLowerCase()] = requestToken;
    }
    init.headers = headers;
    const response = await config.fetch(input, init);
    return acceptResponseAttachments(response, requestToken);
  }

  async function acceptResponseAttachments(response, requestToken) {
    if (!response || typeof response.clone !== "function") {
      return response;
    }
    const contentType = response.headers?.get("content-type") || "";
    const normalizedContentType = contentType.toLowerCase();
    if (
      normalizedContentType.includes("application/x-ndjson") &&
      response.body
    ) {
      const decoder = new TextDecoder();
      const encoder = new TextEncoder();
      let buffer = "";
      const attachmentStream = response.body.pipeThrough(new TransformStream({
        transform(chunk, controller) {
          buffer += decoder.decode(chunk, { stream: true });
          let lineEnd = buffer.indexOf("\n");
          while (lineEnd >= 0) {
            const line = buffer.slice(0, lineEnd + 1);
            buffer = buffer.slice(lineEnd + 1);
            acceptAttachmentLine(line, response.status, requestToken);
            controller.enqueue(encoder.encode(line));
            lineEnd = buffer.indexOf("\n");
          }
        },
        flush(controller) {
          buffer += decoder.decode();
          if (!buffer) {
            return;
          }
          acceptAttachmentLine(buffer, response.status, requestToken);
          controller.enqueue(encoder.encode(buffer));
        },
      }));
      return new Response(attachmentStream, {
        status: response.status,
        statusText: response.statusText,
        headers: response.headers,
      });
    }
    if (!normalizedContentType.includes("application/json")) {
      return response;
    }
    let body;
    try {
      body = await response.clone().json();
    } catch (error) {
      return response;
    }
    acceptAttachmentBody(body, response.status, requestToken);
    return response;
  }

  function acceptAttachmentLine(line, status, requestToken) {
    const content = line.trim();
    if (!content) {
      return;
    }
    let body;
    try {
      body = JSON.parse(content);
    } catch (error) {
      return;
    }
    acceptAttachmentBody(body, status, requestToken);
  }

  function acceptAttachmentBody(body, status, requestToken) {
    if (!body || typeof body !== "object") {
      return;
    }
    if (
      status === 401 &&
      (body.code === "needLogin" || body.code === "expired")
    ) {
      startLogin();
      return;
    }
    if (!Array.isArray(body.att)) {
      return;
    }
    const currentToken = getAccessToken();
    let requestPayload = null;
    let currentPayload = null;
    if (requestToken) {
      requestPayload = decodeJwtPayload(requestToken);
      currentPayload = currentToken ? decodeJwtPayload(currentToken) : null;
      if (
        !requestPayload ||
        !currentPayload ||
        typeof requestPayload.accessId !== "string" ||
        !requestPayload.accessId ||
        currentPayload.accessId !== requestPayload.accessId
      ) {
        return;
      }
    } else if (currentToken) {
      return;
    }

    if (requestPayload && currentPayload) {
      const attachment = body.att.find(function (item) {
        return item && item.type === "ACCESS_TOKEN";
      });
      const renewedToken = normalizeText(attachment && attachment.value);
      if (renewedToken) {
        const renewedPayload = decodeJwtPayload(renewedToken);
        if (
          renewedPayload &&
          typeof renewedPayload.exp === "number" &&
          typeof currentPayload.exp === "number" &&
          renewedPayload.accessId === requestPayload.accessId &&
          renewedPayload.exp > currentPayload.exp
        ) {
          setAccessToken(renewedToken);
        }
      }
    }

    body.att.forEach(function (item) {
      if (!item || item.type !== "EVENT") {
        return;
      }
      const event = normalizeText(item.value);
      if (event) {
        emitEvent(event);
      }
    });
  }

  function startLogin() {
    if (loginStarted) {
      return;
    }
    loginStarted = true;
    const current = root ? new URL(root.location.href) : null;
    login({ redirect: current ? current.pathname + current.search + current.hash : undefined });
  }

  function buildLoginLink(redirect) {
    const target = redirect || config.redirect;
    if (!target) {
      throw new Error("redirect is required");
    }
    const url = new URL(config.loginPath, config.userverOrigin);
    url.searchParams.set("id", String(config.websiteId));
    url.searchParams.set(
      "redirect",
      loginDestination(target, runtime.origin).toString(),
    );
    return url.toString();
  }

  function buildAccountLink(redirect) {
    const url = new URL(buildLoginLink(redirect));
    url.searchParams.set("view", "home");
    return url.toString();
  }

  function buildWalletLink(redirect) {
    const url = new URL(buildLoginLink(redirect));
    url.searchParams.set("view", "wallet");
    return url.toString();
  }

  function buildArticleLink(uuid) {
    return new URL(`/pagew/w/${config.websiteId}/article/${encodeURIComponent(requireText(uuid, "articleUuid"))}`, config.userverOrigin).toString();
  }

  async function openArticle(uuid) {
    let target = buildArticleLink(uuid);
    if (getAccessToken()) {
      const url = new URL(buildLoginLink());
      url.searchParams.set("handoff", await createWebSession());
      url.searchParams.set("continue", target);
      target = url.toString();
    }
    runtime.navigate(target);
    return target;
  }

  function login(options) {
    const url = root ? buildLoginLink(options && options.redirect) : config.loginPage;
    if (!url) throw new Error("loginPage is required for UniApp login");
    if (shellLogin?.available()) {
      void loginInShell(options).catch(error => {
        loginStarted = false;
        root.reportError(error);
      });
    } else {
      runtime.navigate(url);
    }
    return url;
  }

  async function loginInShell(options) {
    if (!shellLogin?.available()) return false;
    const redirect = options?.redirect || config.redirect;
    return shellLogin.open(buildLoginLink(redirect), redirect);
  }

  async function signIn(credentials) {
    const loginData = credentials.authType === "WECHAT_MINIAPP"
      ? { authType: "WECHAT_MINIAPP", appId: requireText(credentials.appId, "appId"), code: requireText(credentials.code, "code"), sessionId: credentials.sessionId }
      : { authType: "PASSWORD", account: requireText(credentials.account, "account"), password: requireText(credentials.password, "password") };
    return authenticate(loginData);
  }

  async function refresh() {
    return authenticate({ authType: "WEBSITE_ACCESS_TOKEN", token: requireText(getAccessToken(), "accessToken") });
  }

  function authenticationError(message, fallback) {
    return typeof message === "string" && message
      ? Object.assign(new Error(message), { name: "UserverBusinessError" })
      : new Error(fallback);
  }

  async function createLoginSession(codeChallenge) {
    const response = await config.fetch(new URL(`/api/w/${config.websiteId}/user-session`, config.userverOrigin).toString(), {
      method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ source: "NORMAL_LINK", codeChallenge }),
    });
    const body = await response.json();
    if (!response.ok || body?.isf) throw authenticationError(body?.msg, "Unable to create login session");
    return requireText(body?.data?.sessionId, "sessionId");
  }

  async function consumeLoginSession(sessionId, codeVerifier) {
    const url = new URL(`/api/w/${config.websiteId}/user-session/${encodeURIComponent(requireText(sessionId, "sessionId"))}`, config.userverOrigin).toString();
    const response = await config.fetch(url, codeVerifier ? { headers: { "X-Session-Verifier": codeVerifier } } : undefined);
    const body = await response.json();
    if (!response.ok || body?.isf || !body?.data?.auth) throw authenticationError(body?.msg, "Login session is not authorized");
    return acceptAuthentication(body.data.auth);
  }

  async function createWebSession() {
    const token = requireText(getAccessToken(), "accessToken");
    const sessionId = await createLoginSession();
    await authenticate({ authType: "WEBSITE_ACCESS_TOKEN", token, sessionId });
    return sessionId;
  }

  async function authenticate(loginData) {
    const response = await config.fetch(new URL(`/api/w/${config.websiteId}/login`, config.userverOrigin).toString(), {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(loginData),
    });
    const body = await response.json();
    if (!response.ok || body?.isf) throw authenticationError(body?.msg, "Login failed");
    return acceptAuthentication(body.data);
  }

  function acceptAuthentication(auth) {
    const token = auth?.accessToken?.accessToken;
    const payload = token && decodeJwtPayload(token);
    if (!payload?.accessId || typeof payload.exp !== "number" || payload.exp * 1000 <= Date.now()) throw new Error("Login returned invalid credentials");
    setCredentials(token, auth.user);
    loginStarted = false;
    return getState();
  }

  async function logout(options) {
    await notificationBinding.detach().catch(error => root?.reportError?.(error));
    clear();
    const redirect =
      !options || options.redirect === undefined
        ? config.afterLogout
        : options.redirect;
    if (redirect !== false) {
      runtime.navigate(root ? new URL(redirect || "/", runtime.origin).toString() : config.loginPage, true);
    }
  }

  async function handleCallback() {
    if (!root) return { handled: false, redirect: null, cleanUrl: null };
    const url = new URL(root.location.href);
    if (url.searchParams.get(LOGOUT_CALLBACK_PARAMETER) === "1") {
      await logout({ redirect: false });
      url.searchParams.delete(LOGOUT_CALLBACK_PARAMETER);
      return {
        handled: true,
        redirect: null,
        cleanUrl: url.toString(),
        status: checkTokenStatus(),
      };
    }
    const token = normalizeText(url.searchParams.get("access_token"));
    if (!token) {
      return { handled: false, redirect: null, cleanUrl: null };
    }
    if (!decodeJwtPayload(token)) {
      throw new Error("Userver callback returned an invalid access token");
    }
    const encodedInfo = normalizeText(url.searchParams.get("user_info"));
    const userInfo = encodedInfo ? decodeUserInfo(encodedInfo) : null;
    setCredentials(token, userInfo);
    const redirect = normalizeText(url.searchParams.get("redirect"));
    url.searchParams.delete("access_token");
    url.searchParams.delete("user_info");
    url.searchParams.delete("redirect");
    return {
      handled: true,
      redirect: redirect
        ? new URL(redirect, root.location.origin).toString()
        : null,
      cleanUrl: url.toString(),
      status: checkTokenStatus(),
    };
  }

  async function start() {
    const callback = await handleCallback();
    if (!callback.handled && shellLogin) await shellLogin.resume().catch(error => root.reportError(error));
    void notificationBinding.sync();
    if (callback.handled) {
      return callback;
    }
    return {
      handled: false,
      redirect: null,
      cleanUrl: null,
      status: checkTokenStatus(),
    };
  }

  function on(type, listener) {
    if (typeof listener !== "function") {
      throw new Error("listener must be a function");
    }
    let listeners;
    if (type === "change") {
      listeners = changeListeners;
    } else if (type === "event") {
      listeners = eventListeners;
    } else {
      throw new Error("Only change and event listeners are supported");
    }
    listeners.add(listener);
    return function () {
      listeners.delete(listener);
    };
  }

  function off(type, listener) {
    if (type === "change") {
      changeListeners.delete(listener);
    } else if (type === "event") {
      eventListeners.delete(listener);
    }
  }

  function emit() {
    void notificationBinding.sync();
    const state = getState();
    changeListeners.forEach(function (listener) {
      listener(state);
    });
  }

  function emitEvent(event) {
    eventListeners.forEach(function (listener) {
      try {
        listener(event);
      } catch (error) {
        if (typeof root?.reportError === "function") {
          root.reportError(error);
        } else if (root?.console && typeof root.console.error === "function") {
          root.console.error(error);
        }
      }
    });
  }

  function storageListener(event) {
    if (!event?.key || event.key === tokenKey || event.key === infoKey) {
      emit();
    }
  }

  const unsubscribe = runtime.subscribe(storageListener);
  const shellLogin = root && input.webShellBrowserLogin
    ? createShellLogin(root, `${tokenKey}:shell-login`, createLoginSession, consumeLoginSession)
    : null;

  return Object.freeze({
    signIn,
    dispose() {
      unsubscribe();
      shellLogin?.dispose();
      notificationBinding.dispose();
      changeListeners.clear();
      eventListeners.clear();
    },
    start: start,
    handleCallback: handleCallback,
    login: login,
    loginInShell,
    logout: logout,
    getAccessToken,
    getUserInfo: getUserInfo,
    refresh: refresh,
    createWebSession: createWebSession,
    createLoginSession,
    consumeLoginSession,
    fetch: authenticatedFetch,
    buildLoginLink: buildLoginLink,
    buildAccountLink: buildAccountLink,
    buildWalletLink: buildWalletLink,
    buildArticleLink: buildArticleLink,
    openArticle: openArticle,
    checkTokenStatus: checkTokenStatus,
    getState: getState,
    on: on,
    off: off,
  });
}

function normalizeConfig(input, runtime) {
  if (!input || typeof input !== "object") {
    throw new Error("auth config is required");
  }
  const websiteId = Number(input.websiteId);
  if (!Number.isInteger(websiteId) || websiteId <= 0) {
    throw new Error("websiteId must be a positive integer");
  }
  const userverOrigin = new URL(
    requireText(input.userverOrigin, "userverOrigin"),
    runtime.origin,
  ).origin;
  const loginUrl = new URL(
    requireText(input.loginPath || "/login", "loginPath"),
    runtime.origin,
  );
  if (loginUrl.origin !== runtime.origin) {
    throw new Error("loginPath must be local");
  }
  const configuredExpirationWindow = Number(input.expirationWindow);
  const expirationWindow =
    Number.isFinite(configuredExpirationWindow) &&
    configuredExpirationWindow > 0
      ? configuredExpirationWindow
      : 2 * 60 * 60 * 1000;
  return Object.freeze({
    loginPage: input.loginPage,
    websiteId: websiteId,
    userverOrigin: userverOrigin,
    loginPath: loginUrl.pathname,
    redirect: requireText(input.redirect, "redirect"),
    afterLogout: input.afterLogout || "/",
    tokenHeader: input.tokenHeader || "Access-Authorization",
    expirationWindow: expirationWindow,
    fetch: runtime.fetch,
    notificationDevicePath: input.notificationDevicePath
      ? requireLocalPath(input.notificationDevicePath, "notificationDevicePath", runtime.origin) : null,
    notificationApplication: input.notificationApplication,
    notificationChannels: input.notificationChannels,
  });
}

function decodeJwtPayload(token) {
  const parts = token.split(".");
  if (parts.length !== 3) {
    return null;
  }
  try {
    return JSON.parse(decodeBase64Url(parts[1]));
  } catch (error) {
    return null;
  }
}

function decodeUserInfo(value) {
  try {
    const parsed = JSON.parse(decodeBase64Url(value));
    if (!parsed || typeof parsed !== "object") {
      throw new Error("Userver callback returned invalid user info");
    }
    return parsed;
  } catch (error) {
    throw new Error("Userver callback returned invalid user info", { cause: error });
  }
}

function decodeBase64Url(value) {
  return btou(atobPolyfill(value.replace(/-/g, "+").replace(/_/g, "/")));
}

function normalizeText(value) {
  return typeof value === "string" && value.trim() ? value.trim() : null;
}

function requireText(value, name) {
  const text = normalizeText(value);
  if (!text) {
    throw new Error(name + " is required");
  }
  return text;
}

function requireLocalPath(value, name, origin) {
  const path = requireText(value, name);
  const url = new URL(path, origin);
  if (
    url.origin !== origin ||
    !url.pathname.startsWith("/") ||
    url.search ||
    url.hash
  ) {
    throw new Error(name + " must be a local path");
  }
  return url.pathname.length > 1 && url.pathname.endsWith("/")
    ? url.pathname.slice(0, -1)
    : url.pathname;
}

function requireAppUrl(value, appBasePath, name, origin) {
  const url = new URL(requireText(value, name), origin);
  if (
    url.origin !== origin ||
    (appBasePath !== "/" &&
      url.pathname !== appBasePath &&
      !url.pathname.startsWith(appBasePath + "/"))
  ) {
    throw new Error(name + " does not belong to " + appBasePath);
  }
  return url.pathname + url.search + url.hash;
}

function loginDestination(target, origin) {
  const url = new URL(target, origin);
  if (url.searchParams.get(LOGOUT_CALLBACK_PARAMETER) === "1") {
    url.searchParams.delete(LOGOUT_CALLBACK_PARAMETER);
  }
  return url;
}

export async function autoConnectUserverAuth(script) {
  const root = typeof window !== "undefined" ? window : null;
  if (!script || !script.dataset || !script.dataset.userverSite) {
    return null;
  }
  const appBasePath = script.dataset.appBasePath || "/";
  const current = new URL(root.location.href);
  const afterLogin =
    script.dataset.afterLogin ||
    current.pathname + current.search + current.hash;
  const connection = await connectUserverAuth({
    site: script.dataset.userverSite,
    appBasePath: appBasePath,
    afterLogin: afterLogin,
    afterLogout: appBasePath,
  });
  if (connection.result.handled && connection.result.redirect) {
    root.location.replace(connection.result.redirect);
    return connection.auth;
  }
  const authRequired = script.dataset.authRequired === "true";
  const status = connection.auth.checkTokenStatus();
  if (
    authRequired &&
    status !== "valid" &&
    status !== "aboutToExpire"
  ) {
    connection.auth.login({ redirect: afterLogin });
  }
  return connection.auth;
}
