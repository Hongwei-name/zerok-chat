<script setup lang="ts">
import { computed } from 'vue'
import DesktopShell from './desktop/DesktopShell.vue'
import MobileShell from './mobile/MobileShell.vue'
import { useDeviceShell } from '../core/composables/useDeviceShell'

const { isMobile } = useDeviceShell()
const shell = computed(() => (isMobile.value ? MobileShell : DesktopShell))
</script>

<template>
  <component :is="shell" />
</template>
