<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    bank: string
    size?: 'sm' | 'md' | 'lg'
  }>(),
  { size: 'md' }
)

const palettes = [
  ['#2f88ff', '#5aa8ff'],
  ['#2b6cb0', '#4d94d8'],
  ['#e64a4a', '#ff7777'],
  ['#f08a24', '#ffb15c'],
  ['#0e9f6e', '#3bc99a'],
  ['#5b6ee1', '#8390f5'],
  ['#b4455c', '#d76b80'],
  ['#6b7280', '#9aa1aa']
]

const initials = computed(() => {
  const cleaned = props.bank.replace(/银行|股份有限公司|有限公司/g, '')
  return cleaned.slice(0, 2) || props.bank.slice(0, 1)
})

const background = computed(() => {
  let hash = 0
  for (const char of props.bank) {
    hash = (hash * 31 + char.charCodeAt(0)) >>> 0
  }
  const [from, to] = palettes[hash % palettes.length]
  return `linear-gradient(135deg, ${from}, ${to})`
})
</script>

<template>
  <span class="bank-mark" :class="`bank-mark--${size}`" :style="{ background }" :title="bank">
    {{ initials }}
  </span>
</template>

<style scoped>
.bank-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 4px;
  color: #fff;
  font-weight: 600;
  letter-spacing: 0.02em;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.25), 0 8px 18px -12px rgba(10, 37, 29, 0.8);
}

.bank-mark--sm {
  width: 34px;
  height: 34px;
  border-radius: 3px;
  font-size: 12px;
}

.bank-mark--md {
  width: 46px;
  height: 46px;
  border-radius: 4px;
  font-size: 15px;
}

.bank-mark--lg {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  font-size: 20px;
}
</style>
