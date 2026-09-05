import { createUserverTracker } from "./tracking.js";
import { getUserverDeviceId } from "./device.js";
import { createNotificationBinding } from "./notifications.js";

const root = typeof window === "undefined" ? globalThis : window;

export async function connectUserverAuth(input) {
  const callbackUrl = new URL(root.location.href);
  const shouldCleanCallback =
    callbackUrl.searchParams.has("access_token") ||
    callbackUrl.searchParams.has("userver_logout");
  try {
    const settings = input && typeof input === "object" ? input : {};
    const site = requireText(settings.site, "site");
    const appBasePath = requireLocalPath(settings.appBasePath, "appBasePath");
    const afterLogin = requireAppUrl(
      settings.afterLogin || appBasePath + "/",
      appBasePath,
      "afterLogin",
    );
    const afterLogout = requireAppUrl(
      settings.afterLogout || afterLogin,
      appBasePath,
      "afterLogout",
    );
    const topSafeArea = normalizeTopSafeArea(settings.topSafeArea);
    const bootstrapPath =
      settings.bootstrapPath ||
      (site === "nfirco"
        ? "/api/userver/auth-bootstrap"
        : "/api/" + encodeURIComponent(site) + "/userver/auth-bootstrap");
    const fetcher = settings.fetch || root.fetch.bind(root);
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
    const callback = new URL(callbackPath, root.location.origin);
    callback.searchParams.set("redirect", afterLogin);
    const auth = createUserverAuth({
      websiteId: body.data.websiteId,
      userverOrigin: body.data.userverOrigin,
      storagePrefix: site,
      redirect: callback.toString(),
      afterLogout: afterLogout,
      tokenHeader: settings.tokenHeader,
      expirationWindow: settings.expirationWindow,
      topSafeArea: topSafeArea,
      fetch: fetcher,
      notificationDevicePath: body.data.notificationDevicePath,
      notificationApplication: settings.notificationApplication || "android",
    });
    const result = await auth.start();
    if (result.handled && result.redirect) {
      requireAppUrl(result.redirect, appBasePath, "callback redirect");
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
    if (shouldCleanCallback && root.history && root.history.replaceState) {
      callbackUrl.searchParams.delete("access_token");
      callbackUrl.searchParams.delete("user_info");
      callbackUrl.searchParams.delete("redirect");
      callbackUrl.searchParams.delete("userver_logout");
      root.history.replaceState(root.history.state, "", callbackUrl.toString());
    }
  }
}

export function createUserverAuth(input) {
  const config = normalizeConfig(input);
  const changeListeners = new Set();
  const eventListeners = new Set();
  const tokenKey = config.storagePrefix + ":access_token";
  const infoKey = config.storagePrefix + ":info";
  let loginStarted = false;
  const notificationBinding = createNotificationBinding({
    root, path: config.notificationDevicePath, application: config.notificationApplication,
    tokenHeader: config.tokenHeader, fetch: config.fetch,
    credentials: () => {
      const token = getAccessToken();
      const payload = token && decodeJwtPayload(token);
      if (!payload?.accessId || typeof payload.exp !== "number" || payload.exp * 1000 <= Date.now()) return null;
      return { token, owner: payload.accessId };
    },
  });

  function getAccessToken() {
    return normalizeText(root.localStorage.getItem(tokenKey));
  }

  function getUserInfo() {
    const raw = root.localStorage.getItem(infoKey);
    if (!raw) {
      return null;
    }
    try {
      const value = JSON.parse(raw);
      return value && typeof value === "object" ? value : null;
    } catch (error) {
      root.localStorage.removeItem(infoKey);
      return null;
    }
  }

  function setCredentials(token, userInfo) {
    root.localStorage.setItem(tokenKey, token);
    if (userInfo) {
      root.localStorage.setItem(infoKey, JSON.stringify(userInfo));
    } else {
      root.localStorage.removeItem(infoKey);
    }
    emit();
  }

  function setAccessToken(token) {
    root.localStorage.setItem(tokenKey, token);
    emit();
  }

  function clear() {
    root.localStorage.removeItem(tokenKey);
    root.localStorage.removeItem(infoKey);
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
    return {
      info: getUserInfo(),
      status: checkTokenStatus(),
    };
  }

  async function authenticatedFetch(input, request) {
    const init = Object.assign({}, request || {});
    const headers = new Headers(init.headers || {});
    let requestToken = getAccessToken();
    const status = checkTokenStatus();
    if (status === "invalid" || status === "expired") {
      clear();
      requestToken = null;
    }
    let deviceId = null;
    try {
      deviceId = await getUserverDeviceId();
    } catch {
      deviceId = null;
    }
    if (deviceId) {
      headers.set("Userver-Device-Id", deviceId);
    }
    if (requestToken) {
      headers.set(config.tokenHeader, requestToken);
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
    clear();
    const current = new URL(root.location.href);
    login({
      redirect: current.pathname + current.search + current.hash,
    });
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
      new URL(target, root.location.origin).toString(),
    );
    if (config.topSafeArea !== null) {
      url.searchParams.set("topSafeArea", String(config.topSafeArea));
    }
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

  function login(options) {
    const url = buildLoginLink(options && options.redirect);
    root.location.assign(url);
    return url;
  }

  async function logout(options) {
    await notificationBinding.detach();
    clear();
    const redirect =
      !options || options.redirect === undefined
        ? config.afterLogout
        : options.redirect;
    if (redirect !== false) {
      root.location.assign(
        new URL(redirect || "/", root.location.origin).toString(),
      );
    }
  }

  async function handleCallback() {
    const url = new URL(root.location.href);
    if (url.searchParams.get("userver_logout") === "1") {
      await notificationBinding.detach();
      clear();
      url.searchParams.delete("userver_logout");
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
    void notificationBinding.sync();
    if (callback.handled) {
      return callback;
    }
    const status = checkTokenStatus();
    if (status === "invalid" || status === "expired") {
      clear();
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
        if (typeof root.reportError === "function") {
          root.reportError(error);
        } else if (root.console && typeof root.console.error === "function") {
          root.console.error(error);
        }
      }
    });
  }

  function storageListener(event) {
    if (event.key === tokenKey || event.key === infoKey) {
      emit();
    }
  }

  root.addEventListener("storage", storageListener);

  return Object.freeze({
    start: start,
    handleCallback: handleCallback,
    login: login,
    logout: logout,
    getUserInfo: getUserInfo,
    fetch: authenticatedFetch,
    buildLoginLink: buildLoginLink,
    buildAccountLink: buildAccountLink,
    buildWalletLink: buildWalletLink,
    checkTokenStatus: checkTokenStatus,
    getState: getState,
    on: on,
    off: off,
  });
}

function normalizeConfig(input) {
  if (!input || typeof input !== "object") {
    throw new Error("auth config is required");
  }
  const websiteId = Number(input.websiteId);
  if (!Number.isInteger(websiteId) || websiteId <= 0) {
    throw new Error("websiteId must be a positive integer");
  }
  const userverOrigin = new URL(
    requireText(input.userverOrigin, "userverOrigin"),
    root.location.origin,
  ).origin;
  const loginUrl = new URL(
    requireText(input.loginPath || "/login", "loginPath"),
    root.location.origin,
  );
  if (loginUrl.origin !== root.location.origin) {
    throw new Error("loginPath must be local");
  }
  const configuredExpirationWindow = Number(input.expirationWindow);
  const expirationWindow =
    Number.isFinite(configuredExpirationWindow) &&
    configuredExpirationWindow > 0
      ? configuredExpirationWindow
      : 2 * 60 * 60 * 1000;
  return Object.freeze({
    websiteId: websiteId,
    userverOrigin: userverOrigin,
    loginPath: loginUrl.pathname,
    redirect: requireText(input.redirect, "redirect"),
    afterLogout: input.afterLogout || "/",
    storagePrefix: requireText(input.storagePrefix, "storagePrefix"),
    tokenHeader: input.tokenHeader || "Access-Authorization",
    expirationWindow: expirationWindow,
    topSafeArea: normalizeTopSafeArea(input.topSafeArea),
    fetch: input.fetch || root.fetch.bind(root),
    notificationDevicePath: input.notificationDevicePath
      ? requireLocalPath(input.notificationDevicePath, "notificationDevicePath") : null,
    notificationApplication: input.notificationApplication || "android",
  });
}

function normalizeTopSafeArea(value) {
  if (value === undefined || value === null || value === "") {
    return null;
  }
  const pixels = Number(value);
  if (!Number.isInteger(pixels) || pixels < 0) {
    throw new Error("topSafeArea must be a non-negative integer");
  }
  return pixels;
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
    throw new Error("Userver callback returned invalid user info");
  }
}

function decodeBase64Url(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const padded = normalized + "=".repeat((4 - (normalized.length % 4)) % 4);
  const binary = root.atob(padded);
  const bytes = Uint8Array.from(binary, function (character) {
    return character.charCodeAt(0);
  });
  return new TextDecoder().decode(bytes);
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

function requireLocalPath(value, name) {
  const path = requireText(value, name);
  const url = new URL(path, root.location.origin);
  if (
    url.origin !== root.location.origin ||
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

function requireAppUrl(value, appBasePath, name) {
  const url = new URL(requireText(value, name), root.location.origin);
  if (
    url.origin !== root.location.origin ||
    (appBasePath !== "/" &&
      url.pathname !== appBasePath &&
      !url.pathname.startsWith(appBasePath + "/"))
  ) {
    throw new Error(name + " does not belong to " + appBasePath);
  }
  return url.pathname + url.search + url.hash;
}

export async function autoConnectUserverAuth(script) {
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
