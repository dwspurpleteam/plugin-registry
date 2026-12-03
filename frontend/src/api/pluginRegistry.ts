import type {
  CreatePluginRequest,
  CreatePluginVersionRequest,
  JsonSchema,
  ManifestSchemaVersions,
  PagedResponse,
  Plugin,
  PluginManifest,
  PluginVersion,
  ProblemDetail,
} from "./types";

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "");
let refreshInProgress: Promise<string | null> | undefined;

function readToken(name: "accessToken" | "refreshToken"): string | null {
  try {
    const raw = localStorage.getItem(`ovMeet-${name}`);
    if (!raw) return null;
    const value: unknown = JSON.parse(raw);
    if (typeof value !== "object" || !value || !("item" in value)) return null;
    return typeof value.item === "string" ? value.item : null;
  } catch {
    return null;
  }
}

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = readToken("refreshToken");
  if (!refreshToken) return null;

  const response = await fetch("/meet/internal-api/v1/auth/refresh", {
    method: "POST",
    headers: { "x-refresh-token": `Bearer ${refreshToken}` },
  });
  if (!response.ok) return null;
  const result: { accessToken?: unknown; refreshToken?: unknown } = await response.json();
  if (typeof result.accessToken !== "string" || readToken("refreshToken") !== refreshToken) return null;
  localStorage.setItem("ovMeet-accessToken", JSON.stringify({ item: result.accessToken }));
  if (typeof result.refreshToken === "string") {
    localStorage.setItem("ovMeet-refreshToken", JSON.stringify({ item: result.refreshToken }));
  }
  return result.accessToken;
}

function refreshToken(): Promise<string | null> {
  if (!refreshInProgress) {
    refreshInProgress = refreshAccessToken().finally(() => { refreshInProgress = undefined; });
  }
  return refreshInProgress;
}

export class ApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const write = options?.method === "POST";
  const send = (token: string | null) => fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: {
      Accept: "application/json",
      ...options?.headers,
      ...(write && token ? { Authorization: `Bearer ${token}` } : {}),
    },
  });
  let response = await send(write ? readToken("accessToken") : null);
  if (write && response.status === 401) {
    const token = await refreshToken();
    if (token) response = await send(token);
  }

  if (!response.ok) {
    if (write && response.status === 401) {
      throw new ApiError("Войдите в meet, чтобы публиковать плагины", 401);
    }
    if (write && response.status === 403) {
      throw new ApiError("Публиковать версии может автор плагина или администратор", 403);
    }
    let problem: ProblemDetail | undefined;
    try {
      problem = (await response.json()) as ProblemDetail;
    } catch {
      problem = undefined;
    }

    const validationMessage = problem?.errors?.length
      ? problem.errors.join("; ")
      : undefined;
    throw new ApiError(
      validationMessage
        ?? problem?.detail
        ?? problem?.title
        ?? `Запрос завершился с кодом ${response.status}`,
      response.status,
    );
  }

  return (await response.json()) as T;
}

export function getPlugins(page: number, limit: number, signal?: AbortSignal) {
  return request<PagedResponse<Plugin>>(
    `/v1/plugins?page=${page}&limit=${limit}`,
    { signal },
  );
}

export function getPluginVersions(
  pluginId: string,
  page: number,
  limit: number,
  signal?: AbortSignal,
) {
  return request<PagedResponse<PluginVersion>>(
    `/v1/plugins/${encodeURIComponent(pluginId)}/versions?page=${page}&limit=${limit}`,
    { signal },
  );
}

export function getPluginManifest(pluginId: string, version: string, signal?: AbortSignal) {
  return request<PluginManifest>(
    `/v1/plugins/${encodeURIComponent(pluginId)}/versions/${encodeURIComponent(version)}/manifest`,
    { signal },
  );
}

export function getManifestSchemaVersions(signal?: AbortSignal) {
  return request<ManifestSchemaVersions>("/v1/manifest-schemas", { signal });
}

export function getManifestSchema(version: string, signal?: AbortSignal) {
  return request<JsonSchema>(`/v1/manifest-schemas/${encodeURIComponent(version)}`, {
    signal,
    headers: { Accept: "application/schema+json" },
  });
}

export function createPlugin(payload: CreatePluginRequest) {
  return request<Plugin>("/v1/plugins", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
}

export function createPluginVersion(pluginId: string, payload: CreatePluginVersionRequest) {
  return request<PluginVersion>(
    `/v1/plugins/${encodeURIComponent(pluginId)}/versions`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    },
  );
}
