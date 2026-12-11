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
  loadItems,
  viewItem,
} = useItemBoard('LOST')
</script>

<template>
  <section class="browse-page section">
    <div class="browse-head">
      <div>
        <div class="eyebrow">CAMPUS COMMUNITY BOARD</div>
        <h1>Lost items</h1>
        <p class="browse-lead">
          Looking for something? Browse lost-item reports from the campus community or submit a report.
        </p>
      </div>
      <RouterLink class="button" :to="reportPath">
        Report a lost item <span aria-hidden="true">↗</span>
      </RouterLink>
    </div>

    <div class="browse-toolbar">
      <ItemFilter
        v-model="filters"
        :categories="categories"
        :locations="locations"
        @reset="loadItems"
      />
    </div>

    <div class="browse-results">
      <ItemList
        :items="items"
        :loading="loading"
        :error="error"
        empty-title="No lost item reports match"
        empty-message="Adjust your filters or check Found items to see if someone turned it in."
        @view="viewItem"
      />
      <div class="browse-crosslink">
        <RouterLink class="text-link" to="/found-items">Check found items <span>↗</span></RouterLink>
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
}
.browse-page h1 {
  font: 700 46px Manrope, sans-serif;
  letter-spacing: -2px;
  margin: 12px 0;
  color: #20332d;
}
.browse-lead {
  max-width: 560px;
  color: #6c7970;
  font-size: 14px;
  line-height: 1.7;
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
