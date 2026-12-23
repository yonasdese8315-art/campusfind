import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import itemService from '../services/itemService'
import { useAuthStore } from './auth'

function unwrapList(result, fallbackKey) {
  if (Array.isArray(result)) return result
  if (Array.isArray(result?.content)) return result.content
  if (fallbackKey && Array.isArray(result?.[fallbackKey])) return result[fallbackKey]
  return []
}

export function useItemBoard(reportType) {
  const route = useRoute()
  const router = useRouter()
  const auth = useAuthStore()
  const initialCategory = route.query.categoryId || route.query.category

  const items = ref([])
  const categories = ref([])
  const locations = ref([])
  const loading = ref(true)
  const error = ref('')
  const page = ref(0)
  const pageSize = 12
  const totalPages = ref(0)
  const totalElements = ref(0)

  const filters = reactive({
    search: '',
    categoryId: typeof initialCategory === 'string' ? initialCategory : '',
    locationId: '',
    status: '',
    sort: 'newest',
    fromDate: '',
    toDate: '',
  })

  async function loadMetadata() {
    const [catRes, locRes] = await Promise.allSettled([
      itemService.getCategories(),
      itemService.getLocations(),
    ])
    if (catRes.status === 'fulfilled') categories.value = unwrapList(catRes.value, 'categories')
    if (locRes.status === 'fulfilled') locations.value = unwrapList(locRes.value, 'locations')
  }

  async function loadItems() {
    loading.value = true
    error.value = ''
    try {
      const result = await itemService.listPublicPage({
        reportType,
        categoryId: filters.categoryId || undefined,
        locationId: filters.locationId || undefined,
        status: filters.status || undefined,
        keyword: filters.search || undefined,
        fromDate: filters.fromDate || undefined,
        toDate: filters.toDate || undefined,
        page: page.value,
        size: pageSize,
        order: filters.sort,
      })
      items.value = unwrapList(result, 'items')
      totalPages.value = Number(result?.totalPages || 0)
      totalElements.value = Number(result?.totalElements || 0)
    } catch (requestError) {
      error.value = requestError.message
    } finally {
      loading.value = false
    }
  }

  watch(() => [route.query.categoryId, route.query.category], ([categoryIdValue, categoryValue]) => {
    const value = categoryIdValue || categoryValue
    const categoryId = typeof value === 'string' ? value : ''
    if (filters.categoryId !== categoryId) {
      filters.categoryId = categoryId
      page.value = 0
      loadItems()
    }
  })

  async function updateFilters(value) {
    Object.assign(filters, value)
    page.value = 0
    await loadItems()
  }

  async function goToPage(nextPage) {
    if (nextPage < 0 || (totalPages.value && nextPage >= totalPages.value)) return
    page.value = nextPage
    await loadItems()
  }

  function viewItem(item) {
    router.push({ name: 'ItemDetails', params: { id: item.publicId ?? item.reportId ?? item.id } })
  }

  function claimItem(item) {
    const id = item.publicId ?? item.reportId ?? item.id
    if (!auth.isAuthenticated.value) {
      router.push({ name: 'Login', query: { redirect: `/items/${id}` } })
      return
    }
    router.push({ name: 'ItemDetails', params: { id }, query: { claim: '1' } })
  }

  const reportPath = computed(() => auth.isAuthenticated.value
    ? { name: 'ReportItem', query: { type: reportType } }
    : { name: 'Login', query: { redirect: `/report-item?type=${reportType}` } })

  onMounted(async () => {
    await Promise.all([loadMetadata(), loadItems()])
  })

  return {
    items,
    categories,
    locations,
    loading,
    error,
    filters,
    page,
    pageSize,
    totalPages,
    totalElements,
    reportPath,
    loadItems,
    updateFilters,
    goToPage,
    viewItem,
    claimItem,
  }
}
