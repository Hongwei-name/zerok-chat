import { afterEach, describe, expect, it, vi } from 'vitest'
import { effectScope, nextTick, ref } from 'vue'
import { useDebouncedSearch } from './useDebouncedSearch'

afterEach(() => {
  vi.useRealTimers()
})

describe('useDebouncedSearch', () => {
  it('updates the search value after the debounce delay', async () => {
    vi.useFakeTimers()
    const searchQuery = ref('')
    const scope = effectScope()
    let debouncedQuery = ref('')

    scope.run(() => {
      debouncedQuery = useDebouncedSearch(searchQuery)
    })

    searchQuery.value = '会话'
    await nextTick()
    expect(debouncedQuery.value).toBe('')

    await vi.advanceTimersByTimeAsync(250)
    expect(debouncedQuery.value).toBe('会话')

    scope.stop()
  })
})
