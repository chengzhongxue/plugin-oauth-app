<script lang="ts" setup>

import {
  VDropdownItem,
  VEntity,
  VEntityField,
  VStatusDot,
  Dialog,
  Toast,
} from "@halo-dev/components";
import { useQueryClient } from "@tanstack/vue-query";
import {type Application} from "@/api/generated";
import { oauthAppCoreApiClient } from '@/api'


const props = withDefaults(
  defineProps<{
    application: Application;
    isSelected?: boolean;
  }>(),
  {
    isSelected: false,
  }
);

const emit = defineEmits<{
  (event: "editing", application: Application): void;
}>();

const queryClient = useQueryClient();

const handleDelete = async () => {
  Dialog.warning({
    title: "删除应用",
    description: "该操作不可恢复",
    confirmType: "danger",
    confirmText: "确认",
    cancelText: "取消",
    onConfirm: async () => {
      try {
        await oauthAppCoreApiClient.application.deleteApplication({
          name: props.application.metadata.name as string,
        });

        Toast.success("删除成功");
      } catch (error) {
        console.error("Failed to delete application", error);
      } finally {
        queryClient.invalidateQueries({ queryKey: ["oauth:applications"] })
      }
    },
  });
};

</script>

<template>
  <VEntity :is-selected="isSelected">
    <template
      #checkbox
    >
      <HasPermission :permissions="['plugin:oauth:app:manage']">
        <slot name="checkbox" />
      </HasPermission>
    </template>
    <template #start>
      <VEntityField
        :title="application.spec.displayName"
        :description="application.spec.description"
      >
      </VEntityField>
    </template>
    <template #end>
      <VEntityField>
        <template #description>
          <span class=":uno: truncate text-xs tabular-nums text-gray-500">
            {{ application.spec.clientId }}
          </span>
        </template>
      </VEntityField>
      <VEntityField v-if="application.metadata.deletionTimestamp">
        <template #description>
          <VStatusDot
            v-tooltip="'刪除中'"
            state="warning"
            animate
          />
        </template>
      </VEntityField>
    </template>
    <template
      #dropdownItems
    >
      <HasPermission :permissions="['plugin:oauth:app:manage']">
        <VDropdownItem @click="emit('editing', application)">
          编辑
        </VDropdownItem>
        <VDropdownItem type="danger" @click="handleDelete">
          删除
        </VDropdownItem>
      </HasPermission>
    </template>
  </VEntity>
</template>
