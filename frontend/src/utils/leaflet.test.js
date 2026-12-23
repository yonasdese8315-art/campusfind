/**
 * @vitest-environment happy-dom
 */
import { describe, it, expect } from 'vitest'
import L from 'leaflet'

describe('Leaflet Integration', () => {
  it('should import leaflet successfully', () => {
    expect(L).toBeDefined()
    expect(typeof L.map).toBe('function')
    expect(typeof L.marker).toBe('function')
    expect(typeof L.tileLayer).toBe('function')
  })

  it('should have correct version format', () => {
    expect(L.version).toBeDefined()
    expect(typeof L.version).toBe('string')
    expect(L.version).toMatch(/^\d+\.\d+\.\d+/)
  })

  it('should have required map methods', () => {
    expect(typeof L.Icon).toBe('function')
    expect(typeof L.LatLng).toBe('function')
    expect(typeof L.LatLngBounds).toBe('function')
  })
})
