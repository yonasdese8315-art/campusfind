/**
 * Password Strength Calculator
 * Returns 'weak', 'medium', or 'strong' based on password characteristics
 */

/**
 * Calculate password strength
 * @param {string} password - The password to evaluate
 * @returns {'weak'|'medium'|'strong'} - Strength level
 */
export function calculateStrength(password) {
  if (!password || password.length === 0) {
    return 'weak'
  }

  const length = password.length
  const hasLower = /[a-z]/.test(password)
  const hasUpper = /[A-Z]/.test(password)
  const hasNumber = /\d/.test(password)
  const hasSpecial = /[^a-zA-Z0-9]/.test(password)
  
  // Count character type variety (0-4)
  const variety = [hasLower, hasUpper, hasNumber, hasSpecial].filter(Boolean).length

  // Check for common weak patterns
  const hasWeakPattern = checkWeakPatterns(password)

  // Weak: Less than 8 chars OR has weak patterns OR only one character type
  if (length < 8 || hasWeakPattern || variety <= 1) {
    return 'weak'
  }

  // Strong: 12+ chars with at least 3 types including special char OR 15+ chars with mixed case
  if ((length >= 12 && variety >= 3 && hasSpecial) || (length >= 15 && hasLower && hasUpper && hasNumber)) {
    return 'strong'
  }

  // Medium: Everything else (8-11 chars with 2+ types, or 12+ without special chars)
  return 'medium'
}

/**
 * Check for common weak password patterns
 * @param {string} password - Password to check
 * @returns {boolean} - True if weak pattern detected
 */
function checkWeakPatterns(password) {
  const lower = password.toLowerCase()
  
  // Common weak passwords (exact matches or very close)
  const exactWeakPatterns = [
    'password', 'password1', 'password12', 'password123',
    '12345678', '123456789', '1234567890',
    'qwerty', 'qwerty123', 'qwertyuiop',
    'abc123', 'abc12345',
    'letmein', 'welcome', 'admin', 'login', 'passw0rd'
  ]
  
  // Check if password exactly matches or is very close to weak pattern
  for (const pattern of exactWeakPatterns) {
    if (lower === pattern || lower === pattern + '!' || lower === pattern + '1') {
      return true
    }
  }
  
  // Check for long sequential numbers (5+ digits in sequence)
  if (/(?:01234|12345|23456|34567|45678|56789)/.test(password)) {
    return true
  }
  
  // Check for long sequential letters (5+ letters in sequence)
  if (/(?:abcde|bcdef|cdefg|defgh|efghi|fghij|ghijk|hijkl|ijklm|jklmn|klmno|lmnop|mnopq|nopqr|opqrs|pqrst|qrstu|rstuv|stuvw|tuvwx|uvwxy|vwxyz)/i.test(password)) {
    return true
  }
  
  // Check for repeated characters (aaa, 111, etc.) - 3 or more same character
  if (/(.)\1{2,}/.test(password)) {
    return true
  }
  
  return false
}

/**
 * Get a human-readable description of the password strength
 * @param {'weak'|'medium'|'strong'} strength - Strength level
 * @returns {string} - Description text
 */
export function getStrengthDescription(strength) {
  const descriptions = {
    weak: 'Your password is weak',
    medium: 'Your password is medium',
    strong: 'Your password is strong'
  }
  return descriptions[strength] || descriptions.weak
}

/**
 * Get color code for strength level
 * @param {'weak'|'medium'|'strong'} strength - Strength level
 * @returns {string} - CSS color code
 */
export function getStrengthColor(strength) {
  const colors = {
    weak: '#a44337',      // Red
    medium: '#d97706',    // Orange
    strong: '#16a34a'     // Green
  }
  return colors[strength] || colors.weak
}

/**
 * Get strength improvement suggestions
 * @param {string} password - The password to evaluate
 * @returns {string[]} - Array of suggestion strings
 */
export function getStrengthSuggestions(password) {
  const suggestions = []
  
  if (!password) {
    return ['Enter a password to see strength']
  }
  
  const length = password.length
  const hasLower = /[a-z]/.test(password)
  const hasUpper = /[A-Z]/.test(password)
  const hasNumber = /\d/.test(password)
  const hasSpecial = /[^a-zA-Z0-9]/.test(password)
  
  if (length < 8) {
    suggestions.push('Use at least 8 characters')
  } else if (length < 12) {
    suggestions.push('Consider using 12+ characters for better security')
  }
  
  if (!hasLower) {
    suggestions.push('Add lowercase letters (a-z)')
  }
  
  if (!hasUpper) {
    suggestions.push('Add uppercase letters (A-Z)')
  }
  
  if (!hasNumber) {
    suggestions.push('Add numbers (0-9)')
  }
  
  if (!hasSpecial) {
    suggestions.push('Add special characters (!@#$%^&*)')
  }
  
  if (checkWeakPatterns(password)) {
    suggestions.push('Avoid common words and patterns')
  }
  
  if (suggestions.length === 0 && calculateStrength(password) === 'strong') {
    suggestions.push('Great! This is a strong password')
  }
  
  return suggestions
}
