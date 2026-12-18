<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ItemForm from '../components/items/ItemForm.vue'
import LoadingSpinner from '../components/common/LoadingSpinner.vue'
import itemService from '../services/itemService'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const locations = ref([])
const loading = ref(true)
const submitting = ref(false)
const error = ref('')

const initialType = computed(() =>
  String(route.query.type || 'LOST').toUpperCase() === 'FOUND' ? 'FOUND' : 'LOST',
)

onMounted(async () => {
  loading.value = true
  try {
    const [catRes, locRes] = await Promise.allSettled([
      itemService.getCategories(),
      itemService.getLocations(),
    ])
    if (catRes.status === 'fulfilled') {
      categories.value = Array.isArray(catRes.value)
        ? catRes.value
        : catRes.value?.content || catRes.value?.categories || []
    }
    if (locRes.status === 'fulfilled') {
      locations.value = Array.isArray(locRes.value)
        ? locRes.value
        : locRes.value?.content || locRes.value?.locations || []
    }
  } finally {
    loading.value = false
  }
})

async function handleSubmit(payload) {
  submitting.value = true
  error.value = ''
  try {
    const created = await itemService.create(payload)
    const id = created?.reportId ?? created?.id
    if (id) {
      await router.push({ name: 'ItemDetails', params: { id } })
    } else {
      await router.push(payload.reportType === 'FOUND' ? '/found-items' : '/lost-items')
    }
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    submitting.value = false
  }
}

function handleCancel() {
  router.back()
}
</script>

<template>
  <section class="report-page section">
    <LoadingSpinner v-if="loading" label="Preparing report form…" />
    <ItemForm
      v-else
      :categories="categories"
      :locations="locations"
      :report-type="initialType"
      :submitting="submitting"
      :error="error"
      @submit="handleSubmit"
      @cancel="handleCancel"
    />
  </section>
</template>

<style scoped>
.report-page {
  min-height: 65vh;
  padding-top: 52px;
  padding-bottom: 88px;
  display: flex;
  justify-content: center;
}
</style>
