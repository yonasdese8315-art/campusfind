import { describe, it, expect } from 'vitest'
import { 
  calculateStrength, 
  getStrengthDescription, 
  getStrengthColor,
  getStrengthSuggestions 
} from './passwordStrength'

describe('calculateStrength', () => {
  it('should return weak for empty password', () => {
    expect(calculateStrength('')).toBe('weak')
    expect(calculateStrength(null)).toBe('weak')
    expect(calculateStrength(undefined)).toBe('weak')
  })

  it('should return weak for short passwords', () => {
    expect(calculateStrength('pass')).toBe('weak')
    expect(calculateStrength('1234567')).toBe('weak')
    expect(calculateStrength('Pass1')).toBe('weak')
  })

  it('should return weak for passwords with common patterns', () => {
    expect(calculateStrength('password')).toBe('weak')
    expect(calculateStrength('password123')).toBe('weak')
    expect(calculateStrength('12345678')).toBe('weak')
    expect(calculateStrength('qwerty123')).toBe('weak')
  })

  it('should return weak for passwords with sequential characters', () => {
    expect(calculateStrength('abcdefgh')).toBe('weak')
    expect(calculateStrength('12345678')).toBe('weak')
    expect(calculateStrength('23456789')).toBe('weak')
  })

  it('should return weak for passwords with repeated characters', () => {
    expect(calculateStrength('aaaa1111')).toBe('weak')
    expect(calculateStrength('Pass111111')).toBe('weak')
  })

  it('should return weak for single character type', () => {
    expect(calculateStrength('lowercase')).toBe('weak')
    expect(calculateStrength('UPPERCASE')).toBe('weak')
    expect(calculateStrength('12345678')).toBe('weak')
  })

  it('should return medium for 8-11 chars with letter and number', () => {
    expect(calculateStrength('MyPass123')).toBe('medium')
    expect(calculateStrength('Test1234')).toBe('medium')
    expect(calculateStrength('User2024')).toBe('medium')
  })

  it('should return medium for 12+ chars without special characters', () => {
    expect(calculateStrength('Password1234')).toBe('medium')
    expect(calculateStrength('MyLongPass2024')).toBe('medium')
  })

  it('should return strong for 12+ chars with letter, number, and special char', () => {
    expect(calculateStrength('MyP@ssw0rd12')).toBe('strong')
    expect(calculateStrength('Secure#Pass2024')).toBe('strong')
    expect(calculateStrength('T3st!ng@Pass')).toBe('strong')
  })

  it('should return strong for 15+ chars with mixed case and number', () => {
    expect(calculateStrength('MyVeryLongPass123')).toBe('strong')
    expect(calculateStrength('ThisIsAStrongPassword2024')).toBe('strong')
  })

  it('should handle case sensitivity correctly', () => {
    // Needs both upper and lower for strong rating  
    expect(calculateStrength('MYACCOUNT2468101')).toBe('medium') // 16 chars but only UPPER+NUM
    expect(calculateStrength('myaccount2468101')).toBe('medium') // 16 chars but only lower+num
    expect(calculateStrength('MyAccount24681017')).toBe('strong') // 17 chars with Upper+lower+num
  })
})

describe('getStrengthDescription', () => {
  it('should return correct description for each strength level', () => {
    expect(getStrengthDescription('weak')).toBe('Your password is weak')
    expect(getStrengthDescription('medium')).toBe('Your password is medium')
    expect(getStrengthDescription('strong')).toBe('Your password is strong')
  })

  it('should return weak description for invalid strength', () => {
    expect(getStrengthDescription('invalid')).toBe('Your password is weak')
    expect(getStrengthDescription(null)).toBe('Your password is weak')
  })
})

describe('getStrengthColor', () => {
  it('should return correct color for each strength level', () => {
    expect(getStrengthColor('weak')).toBe('#a44337')
    expect(getStrengthColor('medium')).toBe('#d97706')
    expect(getStrengthColor('strong')).toBe('#16a34a')
  })

  it('should return weak color for invalid strength', () => {
    expect(getStrengthColor('invalid')).toBe('#a44337')
    expect(getStrengthColor(null)).toBe('#a44337')
  })
})

describe('getStrengthSuggestions', () => {
  it('should suggest entering password when empty', () => {
    const suggestions = getStrengthSuggestions('')
    expect(suggestions).toContain('Enter a password to see strength')
  })

  it('should suggest minimum length for short passwords', () => {
    const suggestions = getStrengthSuggestions('Pass1')
    expect(suggestions.some(s => s.includes('8 characters'))).toBe(true)
  })

  it('should suggest uppercase when missing', () => {
    const suggestions = getStrengthSuggestions('password123')
    expect(suggestions.some(s => s.includes('uppercase'))).toBe(true)
  })

  it('should suggest lowercase when missing', () => {
    const suggestions = getStrengthSuggestions('PASSWORD123')
    expect(suggestions.some(s => s.includes('lowercase'))).toBe(true)
  })

  it('should suggest numbers when missing', () => {
    const suggestions = getStrengthSuggestions('Password')
    expect(suggestions.some(s => s.includes('numbers'))).toBe(true)
  })

  it('should suggest special characters when missing', () => {
    const suggestions = getStrengthSuggestions('Password123')
    expect(suggestions.some(s => s.includes('special characters'))).toBe(true)
  })

  it('should warn about common patterns', () => {
    const suggestions = getStrengthSuggestions('password123')
    expect(suggestions.some(s => s.includes('common words'))).toBe(true)
  })

  it('should congratulate strong passwords', () => {
    const suggestions = getStrengthSuggestions('MyStr0ng!Pass2024')
    expect(suggestions).toContain('Great! This is a strong password')
  })

  it('should suggest longer length for medium passwords', () => {
    const suggestions = getStrengthSuggestions('Pass1234')
    expect(suggestions.some(s => s.includes('12+ characters'))).toBe(true)
  })
})
