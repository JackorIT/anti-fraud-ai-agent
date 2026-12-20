import { ref, watch } from 'vue'

const STORAGE_KEY = 'anti-fraud-theme'

const readStoredTheme = () => {
  try {
    return localStorage.getItem(STORAGE_KEY) === 'dark' ? 'dark' : 'light'
  } catch (e) {
    return 'light'
  }
}

const theme = ref(readStoredTheme())

watch(theme, value => {
  document.documentElement.dataset.theme = value
  try {
    localStorage.setItem(STORAGE_KEY, value)
  } catch (e) {
    // 隐私模式下 localStorage 可能不可用，切换仍然生效
  }
}, { immediate: true })

export function useTheme() {
  const toggleTheme = () => {
    theme.value = theme.value === 'light' ? 'dark' : 'light'
  }

  return { theme, toggleTheme }
}
