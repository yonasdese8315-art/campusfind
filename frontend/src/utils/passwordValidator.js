/**
 * Password validation utility for client-side validation.
 * Must match backend validation requirements.
 */

const MIN_LENGTH = 8
const MAX_LENGTH = 72

/**
 * Validates password strength
 * @param {string} password - The password to validate
 * @returns {Object} - { valid: boolean, errors: string[] }
 */
export function validatePassword(password) {
  const errors = []

  if (!password || password.length === 0) {
    errors.push('Password is required.')
    return { valid: false, errors }
  }

  if (password.length < MIN_LENGTH) {
    errors.push(`Password must be at least ${MIN_LENGTH} characters long.`)
  }

  if (password.length > MAX_LENGTH) {
    errors.push(`Password must not exceed ${MAX_LENGTH} characters.`)
  }

  if (!/[a-zA-Z]/.test(password)) {
    errors.push('Password must contain at least one letter.')
  }

  if (!/\d/.test(password)) {
    errors.push('Password must contain at least one number.')
  }

  return {
    valid: errors.length === 0,
    errors
  }
}

/**
 * Returns the first validation error or null if valid
 * @param {string} password - The password to validate
 * @returns {string|null} - First error message or null
 */
export function getPasswordError(password) {
  const result = validatePassword(password)
  return result.errors.length > 0 ? result.errors[0] : null
}

/**
 * Checks if password is valid (boolean only)
 * @param {string} password - The password to check
 * @returns {boolean}
 */
export function isPasswordValid(password) {
  return validatePassword(password).valid
}

/**
 * Returns requirements description for UI display
 * @returns {string}
 */
export function getPasswordRequirements() {
  return `Password must be ${MIN_LENGTH}-${MAX_LENGTH} characters long and contain at least one letter and one number.`
}
