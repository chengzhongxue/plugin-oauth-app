<script lang="ts" setup>
import {
  Dialog,
  IconAddCircle,
  IconRefreshLine,
  Toast,
  VButton,
  VCard,
  VEmpty,
  VEntityContainer,
  VLoading,
  VPageHeader,
  VPagination,
  VSpace,
} from '@halo-dev/components'
import { useRouteQuery } from '@vueuse/router'
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { Application } from '@/api/generated'
import {chunk} from "lodash-es";
import { oauthAppUcApiClient } from '@/api'
import MaterialSymbolsVerifiedUserOutline from '~icons/material-symbols/verified-user-outline'
import UcApplicationListItem from '@/uc/components/UcApplicationListItem.vue'
import ApplicationEditingModal from '@/components/ApplicationEditingModal.vue'


const editingModal = ref(false)
const selectedApplication = ref<Application>()

const selectedApplicationNames = ref<string[]>([])
const checkedAll = ref(false)

const keyword = useRouteQuery<string>('keyword', '')
const page = useRouteQuery<number>('page', 1, {
  transform: Number,
})
const size = useRouteQuery<number>('size', 20, {
  transform: Number,
})
const selectedSort = useRouteQuery<string | undefined>('sort')
const total = ref(0)

watch(
  () => [selectedSort.value, keyword.value],
  () => {
    page.value = 1
  }
)

const hasFilters = computed(() => {
  return !!selectedSort.value
})

const handleClearFilters = () => {
  selectedSort.value = undefined
}
const {
  data: applications,
  isLoading,
  isFetching,
  refetch,
} = useQuery({
  queryKey: ['uc:oauth:applications', page, size, keyword, selectedSort],
  queryFn: async () => {
    const { data } = await oauthAppUcApiClient.application.listMyApplications({
      page: page.value,
      size: size.value,
      keyword: keyword.value,
      sort: [selectedSort.value].filter(Boolean) as string[],
    })
    total.value = data.total
    return data.items
  },
  keepPreviousData: true,
  refetchInterval: (data) => {
    const hasDeletingApplication = data?.some((application) => application?.metadata.deletionTimestamp)
    return hasDeletingApplication ? 1000 : false
  },
})

const handleDeleteInBatch = async () => {
  Dialog.warning({
    title: '删除所选应用',
    description: '删除所选应用',
    confirmType: 'danger',
    confirmText: '确定',
    cancelText: '取消',
    onConfirm: async () => {
      try {

        const chunks = chunk(selectedApplicationNames.value, 5);

        for (const chunk of chunks) {
          await Promise.all(
            chunk.map((name) => {
              return oauthAppUcApiClient.application.deleteMyApplication({
                name,
              });
            })
          );
        }

        selectedApplicationNames.value = []
        Toast.success('删除成功')
      } catch (e) {
        console.error('Failed to delete application in batch', e)
      } finally {
        refetch()
      }
    },
  })
}

const handleCheckAllChange = () => {
  if (checkedAll.value) {
    selectedApplicationNames.value = applications.value?.map((application) => application.metadata.name) || []
  } else {
    selectedApplicationNames.value = []
  }
}

watch(selectedApplicationNames, (newVal) => {
  checkedAll.value = newVal.length === applications.value?.length
})

const onEditingModalClose = () => {
  selectedApplication.value = undefined
  editingModal.value = false
  refetch()
}

const handleOpenEditingModal = (application?: Application) => {
  selectedApplication.value = application
  editingModal.value = true
}
</script>
<template>
  <ApplicationEditingModal :uc="true"  v-if="editingModal" :application="selectedApplication" @close="onEditingModalClose" />
  <VPageHeader title="应用">
    <template #icon>
      <MaterialSymbolsVerifiedUserOutline />
    </template>
    <template #actions>
      <VButton
        type="secondary"
        @click="editingModal = true"
      >
        <template #icon>
          <IconAddCircle />
        </template>
        新建
      </VButton>
    </template>
  </VPageHeader>
  <div class="m-0 md:m-4">
    <VCard :body-class="[':uno: !p-0']">
      <template #header>
        <div class=":uno: block w-full bg-gray-50 px-4 py-3">
          <div
            class=":uno: relative flex h-9 flex-col flex-wrap items-start gap-4 sm:flex-row sm:items-center"
          >
            <div class=":uno: hidden items-center sm:flex">
              <input v-model="checkedAll" type="checkbox" @change="handleCheckAllChange" />
            </div>
            <div class=":uno: flex w-full flex-1 items-center sm:w-auto">
              <VSpace v-if="selectedApplicationNames.length > 0">
                <VButton
                  type="danger"
                  @click="handleDeleteInBatch"
                >
                  删除
                </VButton>
              </VSpace>
              <SearchInput v-else v-model="keyword" />
            </div>
            <VSpace spacing="lg" class=":uno: flex-wrap">
              <FilterCleanButton v-if="hasFilters" @click="handleClearFilters" />
              <FilterDropdown
                v-model="selectedSort"
                label="排序"
                :items="[
                  {
                    label: '默认',
                  },
                  {
                    label: '较近创建',
                    value: 'metadata.creationTimestamp,desc',
                  },
                  {
                    label: '较早创建',
                    value: 'metadata.creationTimestamp,asc',
                  }
                ]"
              />
              <div class=":uno: flex flex-row gap-2">
                <div
                  class=":uno: group cursor-pointer rounded p-1 hover:bg-gray-200"
                  @click="refetch()"
                >
                  <IconRefreshLine
                    v-tooltip="'刷新'"
                    :class="{ ':uno: animate-spin text-gray-900': isFetching }"
                    class=":uno: h-4 w-4 text-gray-600 group-hover:text-gray-900"
                  />
                </div>
              </div>
            </VSpace>
          </div>
        </div>
      </template>
      <VLoading v-if="isLoading" />
      <Transition v-else-if="!applications?.length" appear name="fade">
        <VEmpty message="你可以尝试刷新或者新建应用" title="当前没有应用">
          <template #actions>
            <VSpace>
              <VButton @click="() => refetch"> 刷新 </VButton>
              <VButton
                type="secondary"
                @click="editingModal = true"
              >
                <template #icon>
                  <IconAddCircle class=":uno: h-full w-full" />
                </template>
                新建
              </VButton>
            </VSpace>
          </template>
        </VEmpty>
      </Transition>
      <Transition appear name="fade">
        <VEntityContainer>
          <UcApplicationListItem
            v-for="(application, index) in applications"
            :key="index"
            :application="application"
            :is-selected="selectedApplication?.metadata.name === application.metadata.name"
            @editing="handleOpenEditingModal"
          >
            <template #checkbox>
              <input
                v-model="selectedApplicationNames"
                :value="application.metadata.name"
                name="uc-application-checkbox"
                type="checkbox"
              />
            </template>
          </UcApplicationListItem>
        </VEntityContainer>
      </Transition>
      <template #footer>
        <VPagination
          v-model:page="page"
          v-model:size="size"
          page-label="页"
          size-label="条 / 页"
          :total-label="`共 ${total} 项数据`"
          :total="total"
          :size-options="[20, 30, 50, 100]"
        />
      </template>
    </VCard>
  </div>
</template>
