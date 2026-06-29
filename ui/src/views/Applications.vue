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
} from "@halo-dev/components";
import { useQuery } from "@tanstack/vue-query";
import { useRouteQuery } from "@vueuse/router";
import { chunk } from "lodash-es";
import { computed, ref, watch } from "vue";
import ApplicationListItem from "@/components/ApplicationListItem.vue";
import ApplicationEditingModal from "@/components/ApplicationEditingModal.vue";
import { oauthAppApiClient, oauthAppCoreApiClient } from '@/api'
import type { Application } from '@/api/generated'
import MaterialSymbolsVerifiedUserOutline from '~icons/material-symbols/verified-user-outline'

const checkAll = ref(false);
const selectedApplicationNames = ref<string[]>([]);
const keyword = useRouteQuery<string>("keyword", "");
const selectedSort = useRouteQuery<string | undefined>("sort");

watch(
  () => [
    selectedSort.value,
    keyword.value,
  ],
  () => {
    page.value = 1;
  }
);

const hasFilters = computed(() => {
  return (
    selectedSort.value
  );
});

function handleClearFilters() {
  selectedSort.value = undefined;
}

const page = useRouteQuery<number>("page", 1, {
  transform: Number,
});
const size = useRouteQuery<number>("size", 20, {
  transform: Number,
});
const total = ref(0);

const {
  data: applications,
  isLoading,
  isFetching,
  refetch,
} = useQuery({
  queryKey: [
    "oauth:applications",
    page,
    size,
    selectedSort,
    keyword
  ],
  queryFn: async () => {
    
    const { data } = await oauthAppApiClient.application.listApplications(
        {
          page: page.value,
          size: size.value,
          sort: [selectedSort.value].filter(Boolean) as string[],
          keyword: keyword.value,
        }
    );

    total.value = data.total;

    return data.items;
  },
  refetchInterval: (data) =>  {
    const deleting = data?.filter(
            (application) => !!application.metadata.deletionTimestamp
    );
    return deleting?.length ? 1000 : false;
  },
});

const handleCheckAllChange = (e: Event) => {
  const { checked } = e.target as HTMLInputElement;

  if (checked) {
    selectedApplicationNames.value =
      applications.value?.map((application) => {
              return application.metadata.name;
            }) || [];
  } else {
    selectedApplicationNames.value = [];
  }
};

const isSelection = (application: Application) => {
  return selectedApplicationNames.value.includes(application.metadata.name);
};

watch(
    () => selectedApplicationNames.value,
    (newValue) => {
      checkAll.value = newValue.length === applications.value?.length;
    }
);

const handleDeleteInBatch = async () => {
  Dialog.warning({
    title: "删除所选应用",
    description: "该操作不可恢复",
    confirmType: "danger",
    confirmText: "确认",
    cancelText: "取消",
    onConfirm: async () => {
      try {
        const commentChunk = chunk(selectedApplicationNames.value, 5);

        for (const item of commentChunk) {
          await Promise.all(
              item.map((name: string) => {
                return oauthAppCoreApiClient.application.deleteApplication({
                  name,
                });
              })
          );
        }

        selectedApplicationNames.value = [];

        Toast.success("删除成功");
      } catch (e) {
        console.error("Failed to delete applications in batch", e);
      } finally {
        refetch();
      }
    },
  });
};

const editingModal = ref(false);
const selectedApplication = ref<Application>();
const handleOpenEditingModal = (application?: Application) => {
  selectedApplication.value = application;
  editingModal.value = true;
};
const onEditingModalClose = () => {
  selectedApplication.value = undefined;
  editingModal.value = false;
};

</script>
<template>
  <ApplicationEditingModal 
    v-if="editingModal" 
    :application="selectedApplication"
    @close="onEditingModalClose" 
  />
  <VPageHeader title="OAuth 应用">
    <template #icon>
      <MaterialSymbolsVerifiedUserOutline />
    </template>

    <template #actions>
      <VButton
        v-permission="['plugin:oauth:app:manage']"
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
  <div class=":uno: m-0 md:m-4">
    <VCard :body-class="[':uno: !p-0']">
      <template #header>
        <div class=":uno: block w-full bg-gray-50 px-4 py-3">
          <div
            class=":uno: relative flex flex-col flex-wrap items-start gap-4 sm:flex-row sm:items-center"
          >
            <div
              v-permission="['plugin:oauth:app:manage']"
              class=":uno: hidden items-center sm:flex"
            >
              <input
                v-model="checkAll"
                type="checkbox"
                @change="handleCheckAllChange"
              />
            </div>
            <div class=":uno: flex w-full flex-1 items-center sm:w-auto">
              <SearchInput
                v-if="!selectedApplicationNames.length"
                v-model="keyword"
              />
              <VSpace v-else>
                <VButton type="danger" @click="handleDeleteInBatch">
                  删除
                </VButton>
              </VSpace>
            </div>
            <VSpace spacing="lg" class=":uno: flex-wrap">
              <FilterCleanButton
                v-if="hasFilters"
                @click="handleClearFilters"
              />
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
                  },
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
        <VEmpty
          message="你可以尝试刷新或者修改筛选条件"
          title="当前没有应用"
        >
          <template #actions>
            <VSpace>
              <VButton @click="refetch">
                刷新
              </VButton>
              <VButton type="secondary" @click="editingModal = true">
                <template #icon>
                  <IconAddCircle />
                </template>
                新建
              </VButton>
            </VSpace>
          </template>
        </VEmpty>
      </Transition>
      <Transition v-else appear name="fade">
        <VEntityContainer>
          <ApplicationListItem
            v-for="application in applications"
            :key="application.metadata.name"
            :application="application"
            :is-selected="isSelection(application)"
            @editing="handleOpenEditingModal"
          >
            <template #checkbox>
              <input
                v-model="selectedApplicationNames"
                :value="application.metadata.name"
                name="application-checkbox"
                type="checkbox"
              />
            </template>
          </ApplicationListItem>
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
