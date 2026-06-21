const DEFAULT_SESSION_TIMEOUT_SECONDS = 30 * 60

export function resolveSessionTimeoutMs(seconds) {
  const parsed = Number(seconds)
  const safeSeconds = Number.isFinite(parsed) && parsed > 0 ? parsed : DEFAULT_SESSION_TIMEOUT_SECONDS
  return safeSeconds * 1000
}
