import { onScopeDispose, ref, watch, type Ref } from 'vue'

const SEARCH_DEBOUNCE_MS = 250

export function useDebouncedSearch(searchQuery: Ref<string>) {
  const debouncedQuery = ref(searchQuery.value)
  let timeoutId: ReturnType<typeof setTimeout> | undefined

  watch(searchQuery, (query) => {
    if (timeoutId !== undefined) {
      clearTimeout(timeoutId)
    }

    timeoutId = setTimeout(() => {
      debouncedQuery.value = query
    }, SEARCH_DEBOUNCE_MS)
  })

  onScopeDispose(() => {
    if (timeoutId !== undefined) {
      clearTimeout(timeoutId)
    }
  })

  return debouncedQuery
}
