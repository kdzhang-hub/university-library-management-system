export function isSessionExpiredStatus(status) {
  return Number(status) === 401
}
