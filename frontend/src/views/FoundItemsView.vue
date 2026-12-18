<script setup>
import { RouterLink } from 'vue-router'
import ItemFilter from '../components/items/ItemFilter.vue'
import ItemList from '../components/items/ItemList.vue'
import { useItemBoard } from '../stores/useItemBoard'

const {
  items,
  categories,
  locations,
  loading,
  error,
  filters,
  reportPath,
  viewItem,
  claimItem,
} = useItemBoard('FOUND')

function applyFilters(value) {
  Object.assign(filters, value)
}
</script>

<template>
  <section class="browse-page section">
    <div class="browse-head">
      <div>
        <div class="eyebrow">GOOD PEOPLE, GOOD FINDS</div>
        <h1>Found items</h1>
        <p class="browse-lead">
          Browse items found across campus. If one belongs to you, open it and submit an ownership claim with proof.
        </p>
      </div>
      <RouterLink class="button button--gold" :to="reportPath">
        Report a found item <span aria-hidden="true">↗</span>
      </RouterLink>
    </div>

    <div class="browse-toolbar">
      <ItemFilter
        :model-value="filters"
        :categories="categories"
        :locations="locations"
        @update:model-value="applyFilters"
      />
    </div>

    <div class="browse-results">
      <ItemList
        :items="items"
        :loading="loading"
        :error="error"
        empty-title="No found item reports match"
        empty-message="Adjust your filters or post a Lost item report so finders can contact you."
        @view="viewItem"
        @claim="claimItem"
      />
      <div class="browse-crosslink">
        <RouterLink class="text-link" to="/lost-items">See lost item reports <span>↗</span></RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
.browse-page {
  padding-top: 64px;
  padding-bottom: 96px;
  min-height: 65vh;
}
.browse-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 20px;
  flex-wrap: wrap;
  padding: 26px 28px;
  border-radius: 14px;
  background: linear-gradient(120deg, #062d5c 0%, #0a468c 100%);
  color: #fff;
  box-shadow: var(--shadow-md);
}
.browse-head .eyebrow {
  color: var(--bdu-gold);
}
.browse-page h1 {
  font: 800 clamp(28px, 3.6vw, 40px) Manrope, sans-serif;
  letter-spacing: -0.03em;
  margin: 8px 0;
  color: #fff;
}
.browse-lead {
  max-width: 560px;
  color: #dbe8f8;
  font-size: 13.5px;
  line-height: 1.65;
  margin: 0;
}
.browse-toolbar {
  margin-top: 28px;
}
.browse-results {
  margin-top: 24px;
}
.browse-crosslink {
  margin-top: 28px;
  text-align: center;
}
@media (max-width: 650px) {
  .browse-page {
    padding-top: 42px;
  }
  .browse-page h1 {
    font-size: 36px;
  }
}
</style>
