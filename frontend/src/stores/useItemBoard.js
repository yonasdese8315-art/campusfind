import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import itemService from '../services/itemService'
import { useAuthStore } from './auth'

function unwrapList(result, fallbackKey) {
  if (Array.isArray(result)) return result
  if (Array.isArray(result?.content)) return result.content
  if (fallbackKey && Array.isArray(result?.[fallbackKey])) return result[fallbackKey]
  return []
}

export function useItemBoard(reportType) {
  const router = useRouter()
  const auth = useAuthStore()

  const items = ref([])
  const categories = ref([])
  const locations = ref([])
  const loading = ref(true)
  const error = ref('')

  const filters = reactive({
    search: '',
    categoryId: '',
    locationId: '',
    status: '',
    sort: 'newest',
  })

  async function loadMetadata() {
    const [catRes, locRes] = await Promise.allSettled([
      itemService.getCategories(),
      itemService.getLocations(),
    ])
    if (catRes.status === 'fulfilled') {
      categories.value = unwrapList(catRes.value, 'categories')
    }
    if (locRes.status === 'fulfilled') {
      locations.value = unwrapList(locRes.value, 'locations')
    }
  }

  async function loadItems() {
    loading.value = true
    error.value = ''
    try {
      const result = await itemService.listPublic({
        reportType,
        categoryId: filters.categoryId || undefined,
        locationId: filters.locationId || undefined,
        status: filters.status || undefined,
        keyword: filters.search || undefined,
      })
      items.value = unwrapList(result, 'items')
    } catch (requestError) {
      error.value = requestError.message
    } finally {
      loading.value = false
    }
  }

  const filteredItems = computed(() => {
    const query = filters.search.toLowerCase()
    const list = items.value.filter((item) => {
      const itemReportType = String(item.reportType || item.type || reportType).toUpperCase()
      if (itemReportType !== reportType) return false

      if (filters.categoryId) {
        const catId = String(item.categoryId ?? item.category?.categoryId ?? item.category?.id ?? '')
        if (catId !== String(filters.categoryId)) return false
      }

      if (filters.locationId) {
        const locId = String(item.locationId ?? item.location?.locationId ?? item.location?.id ?? '')
        if (locId !== String(filters.locationId)) return false
      }

      if (filters.status) {
        const st = String(item.status || '').toUpperCase()
        if (st !== filters.status) return false
      }

      if (query) {
        const hay = `${item.itemName || item.name || ''} ${item.description || ''} ${item.locationName || item.location?.buildingName || ''}`.toLowerCase()
        if (!hay.includes(query)) return false
      }

      return true
    })

    return [...list].sort((a, b) => {
      const dateA = new Date(a.incidentDate || a.createdAt || 0).getTime()
      const dateB = new Date(b.incidentDate || b.createdAt || 0).getTime()
      return filters.sort === 'oldest' ? dateA - dateB : dateB - dateA
    })
  })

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

  const reportPath = computed(() =>
    auth.isAuthenticated.value
      ? { name: 'ReportItem', query: { type: reportType } }
      : { name: 'Login', query: { redirect: `/report-item?type=${reportType}` } },
  )

  onMounted(async () => {
    await Promise.all([loadMetadata(), loadItems()])
  })

  return {
    items: filteredItems,
    categories,
    locations,
    loading,
    error,
    filters,
    reportPath,
    loadItems,
    viewItem,
    claimItem,
  }
}
