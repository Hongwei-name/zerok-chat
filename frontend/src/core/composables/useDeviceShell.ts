import { onBeforeUnmount, onMounted, ref } from 'vue'

export function useDeviceShell() {
  const mediaQuery = window.matchMedia('(max-width: 767px)')
  const isMobile = ref(mediaQuery.matches)

  function updateShell() {
    isMobile.value = mediaQuery.matches
  }

  onMounted(() => mediaQuery.addEventListener('change', updateShell))
  onBeforeUnmount(() => mediaQuery.removeEventListener('change', updateShell))

  return { isMobile }
}
