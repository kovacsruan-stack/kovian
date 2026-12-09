import { describe, expect, it } from 'vitest'
import { queryClient } from './queryClient'

describe('KOVI query client', () => { it('uses bounded retry defaults', () => { expect(queryClient.getDefaultOptions().queries?.retry).toBe(1); expect(queryClient.getDefaultOptions().mutations?.retry).toBe(0) }) })
