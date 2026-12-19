export type ApiError = {
  success: false;
  error: { code: string; message: string; details?: Record<string, unknown> };
  timestamp: string;
};

export type ApiSuccess<T> = {
  success: true;
  data: T;
};

export class ApiRequestError extends Error {
  constructor(
    public readonly code: string,
    message: string,
    public readonly status: number,
  ) {
    super(message);
  }
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  const isForm = typeof FormData !== "undefined" && init.body instanceof FormData;
  if (!isForm && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  const response = await fetch(path, {
    ...init,
    credentials: "include",
    headers,
  });
  const json = (await response.json().catch(() => null)) as ApiSuccess<T> | ApiError | null;
  if (!response.ok || !json || json.success === false) {
    const error = json && "error" in json ? json.error : { code: "NETWORK_ERROR", message: "Request failed." };
    throw new ApiRequestError(error.code, error.message, response.status);
  }
  return json.data;
}
