import { defineStore } from 'pinia'
import { ref } from 'vue'
import { BOOK_KEY, MODE_KEY, getMode } from '../services/campus'
import type { Scenario } from '../services/types'
export const INTENT_KEY = 'cadence.v1.intent'
export const useDemo = defineStore('demo', () => {
  const mode = ref(getMode())
  const revision = ref(0)
  function setMode(value: Scenario) { localStorage.setItem(MODE_KEY, value); mode.value = value }
  async function reset() {
    await navigator.locks.request(BOOK_KEY, () => {
      localStorage.removeItem(BOOK_KEY)
      localStorage.removeItem('cadence.resource.clock')
      sessionStorage.removeItem(INTENT_KEY)
      setMode('normal')
    })
    revision.value++
  }
  return { mode, revision, setMode, reset }
})
