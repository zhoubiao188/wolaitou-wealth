import { onScopeDispose, shallowReactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { PageResult } from '@/types'

export function usePagedList<T>(
  fetchPage: (page: number, size: number) => Promise<PageResult<T>>,
  errorMessage: string,
  size: number
) {
  const list = shallowReactive({
    items: [] as T[],
    page: 1,
    total: 0,
    loading: false,
    size,
    load
  })

  // 快速翻页或切换筛选时，仅最后一次请求可以更新列表和加载状态。
  let requestId = 0
  onScopeDispose(() => {
    requestId++
  })

  async function load(page: number = list.page): Promise<void> {
    const id = ++requestId
    list.page = page
    list.loading = true
    try {
      const result = await fetchPage(page, size)
      if (id !== requestId) return

      const lastPage = Math.max(1, Math.ceil(result.total / size))
      if (page > lastPage && result.total > 0) return load(lastPage)

      list.page = Math.min(page, lastPage)
      list.items = result.items
      list.total = result.total
    } catch (error) {
      if (id !== requestId) return
      ElMessage.error(error instanceof Error ? error.message : errorMessage)
      list.items = []
      list.total = 0
    } finally {
      if (id === requestId) list.loading = false
    }
  }

  return list
}
