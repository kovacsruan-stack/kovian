import { describe, expect, it } from 'vitest'
import { queryClient } from './queryClient'

describe('Fitness query client', () => { it('uses safe cache defaults', () => { expect(queryClient.getDefaultOptions().queries?.staleTime).toBe(30000); expect(queryClient.getDefaultOptions().mutations?.retry).toBe(0) }) })
