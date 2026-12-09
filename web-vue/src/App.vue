<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SiteHeader from '@/components/SiteHeader.vue'
import SiteFooter from '@/components/SiteFooter.vue'

const route = useRoute()
const blank = computed(() => route.meta.blank === true)
</script>

<template>
  <div class="app-shell">
    <SiteHeader v-if="!blank" />
    <main class="app-main" :class="{ 'app-main--blank': blank }">
      <router-view v-slot="{ Component }">
        <component :is="Component" />
      </router-view>
    </main>
    <SiteFooter v-if="!blank" />
  </div>
</template>
