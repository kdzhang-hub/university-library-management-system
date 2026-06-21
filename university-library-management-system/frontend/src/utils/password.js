export const STRONG_PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[!@#$%*\-_+]).{12,64}$/

export function isStrongPassword(value) {
  return STRONG_PASSWORD_PATTERN.test(value || '')
}
