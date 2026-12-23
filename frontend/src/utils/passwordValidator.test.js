import { describe, it, expect } from 'vitest'
import { validatePassword, getPasswordError, isPasswordValid, getPasswordRequirements } from './passwordValidator'

describe('Password Validator', () => {
  describe('validatePassword', () => {
    it('should accept valid passwords', () => {
      expect(validatePassword('password123').valid).toBe(true)
      expect(validatePassword('MyP@ssw0rd').valid).toBe(true)
      expect(validatePassword('abcd1234').valid).toBe(true)
      expect(validatePassword('Test1234').valid).toBe(true)
    })

    it('should reject password too short', () => {
      const result = validatePassword('pass1')
      expect(result.valid).toBe(false)
      expect(result.errors).toContain('Password must be at least 8 characters long.')
    })

    it('should reject password too long', () => {
      const tooLong = 'a1'.repeat(40) // 80 characters
      const result = validatePassword(tooLong)
      expect(result.valid).toBe(false)
      expect(result.errors.some(e => e.includes('72 characters'))).toBe(true)
    })

    it('should reject password without letter', () => {
      const result = validatePassword('12345678')
      expect(result.valid).toBe(false)
      expect(result.errors.some(e => e.includes('letter'))).toBe(true)
    })

    it('should reject password without number', () => {
      const result = validatePassword('abcdEFGH')
      expect(result.valid).toBe(false)
      expect(result.errors.some(e => e.includes('number'))).toBe(true)
    })

    it('should reject empty password', () => {
      const result = validatePassword('')
      expect(result.valid).toBe(false)
      expect(result.errors).toContain('Password is required.')
    })

    it('should reject null password', () => {
      const result = validatePassword(null)
      expect(result.valid).toBe(false)
      expect(result.errors).toContain('Password is required.')
    })

    it('should return multiple errors for multiple issues', () => {
      const result = validatePassword('123') // too short + no letter
      expect(result.valid).toBe(false)
      expect(result.errors.length).toBeGreaterThan(1)
    })

    it('should accept password with special characters', () => {
      expect(validatePassword('P@ssw0rd!').valid).toBe(true)
      expect(validatePassword('My$ecure1Pass').valid).toBe(true)
    })

    it('should accept password at boundaries', () => {
      // Exactly 8 characters
      expect(validatePassword('abcd1234').valid).toBe(true)
      
      // Exactly 72 characters
      const exactly72 = 'a1234567'.repeat(9)
      expect(validatePassword(exactly72).valid).toBe(true)
    })
  })

  describe('getPasswordError', () => {
    it('should return first error for invalid password', () => {
      const error = getPasswordError('123')
      expect(error).toBeTruthy()
      expect(typeof error).toBe('string')
    })

    it('should return null for valid password', () => {
      const error = getPasswordError('password123')
      expect(error).toBeNull()
    })
  })

  describe('isPasswordValid', () => {
    it('should return true for valid passwords', () => {
      expect(isPasswordValid('password123')).toBe(true)
      expect(isPasswordValid('Test1234')).toBe(true)
    })

    it('should return false for invalid passwords', () => {
      expect(isPasswordValid('short1')).toBe(false)
      expect(isPasswordValid('12345678')).toBe(false)
      expect(isPasswordValid('abcdefgh')).toBe(false)
      expect(isPasswordValid('')).toBe(false)
    })
  })

  describe('getPasswordRequirements', () => {
    it('should return requirements description', () => {
      const req = getPasswordRequirements()
      expect(req).toBeTruthy()
      expect(req).toContain('8')
      expect(req).toContain('72')
      expect(req).toContain('letter')
      expect(req).toContain('number')
    })
  })
})
