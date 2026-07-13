const root = typeof window === "undefined" ? globalThis : window;

export async function connectUserverAuth(input) {
  const callbackUrl = new URL(root.location.href);
  const shouldCleanCallback = callbackUrl.searchParams.has("access_token");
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

    const callback = new URL(appBasePath + "/", root.location.origin);
    callback.searchParams.set("redirect", afterLogin);
    const auth = createUserverAuth({
      websiteId: body.data.websiteId,
      userverOrigin: body.data.userverOrigin,
      storagePrefix: site,
      redirect: callback.toString(),
      afterLogout: afterLogout,
      tokenHeader: settings.tokenHeader,
      expirationWindow: settings.expirationWindow,
    });
    const result = await auth.start();
    if (result.handled && result.redirect) {
      requireAppUrl(result.redirect, appBasePath, "callback redirect");
    }
    return Object.freeze({ auth: auth, result: result, bootstrap: body.data });
  } finally {
    if (shouldCleanCallback && root.history && root.history.replaceState) {
      callbackUrl.searchParams.delete("access_token");
      callbackUrl.searchParams.delete("user_info");
      callbackUrl.searchParams.delete("redirect");
      root.history.replaceState(root.history.state, "", callbackUrl.toString());
    }
  }
}

export function createUserverAuth(input) {
  const config = normalizeConfig(input);
  const listeners = new Set();
  const tokenKey = config.storagePrefix + ":access_token";
  const infoKey = config.storagePrefix + ":info";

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
      accessToken: getAccessToken(),
      info: getUserInfo(),
      status: checkTokenStatus(),
    };
  }

  function getAuthHeaders(headers) {
    const result = Object.assign({}, headers || {});
    const token = getAccessToken();
    if (token) {
      result[config.tokenHeader] = token;
    }
    return result;
  }

  function createFetch(options) {
    const settings = options || {};
    const fetcher = settings.fetch || root.fetch.bind(root);
    const baseUrl = (settings.baseUrl || "").replace(/\/+$/, "");
    return function (path, request) {
      const init = Object.assign({}, request || {});
      init.headers = getAuthHeaders(init.headers);
      return fetcher(baseUrl + path, init);
    };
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
    return url.toString();
  }

  function login(options) {
    const url = buildLoginLink(options && options.redirect);
    root.location.assign(url);
    return url;
  }

  async function logout(options) {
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
    if (type !== "change" || typeof listener !== "function") {
      throw new Error("Only change listeners are supported");
    }
    listeners.add(listener);
    return function () {
      listeners.delete(listener);
    };
  }

  function off(type, listener) {
    if (type === "change") {
      listeners.delete(listener);
    }
  }

  function emit() {
    const state = getState();
    listeners.forEach(function (listener) {
      listener(state);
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
    clear: clear,
    getAccessToken: getAccessToken,
    getUserInfo: getUserInfo,
    getAuthHeaders: getAuthHeaders,
    createFetch: createFetch,
    buildLoginLink: buildLoginLink,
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
    (url.pathname !== appBasePath &&
      !url.pathname.startsWith(appBasePath + "/"))
  ) {
    throw new Error(name + " does not belong to " + appBasePath);
  }
  return url.pathname + url.search + url.hash;
}
