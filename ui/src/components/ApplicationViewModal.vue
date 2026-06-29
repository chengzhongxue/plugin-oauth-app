<script setup lang="ts">
import type {Application} from "@/api/generated";
import {VModal, VSpace, VButton} from "@halo-dev/components";
import {ref} from "vue";


const props = withDefaults(
  defineProps<{
    application: Application;
  }>(),
  {
  },
);
const emit = defineEmits<{
  (event: "close"): void;
}>();
const modal = ref<InstanceType<typeof VModal> | null>(null);

</script>
<template>
  <VModal
    ref="modal"
    title="查看应用"
    :centered="false"
    :width="500"
    @close="emit('close')">
    <div class=":uno: flex flex-col gap-2 text-sm mb-2">
      <div class=":uno: flex flex-col gap-2">
        <span class=":uno: text-gray-500">
          Client Id
        </span>
        <span>
          {{ application.spec.clientId }}
        </span>
      </div>
      <div class=":uno: flex flex-col gap-2">
        <span class=":uno: text-gray-500">
          Client Secret
        </span>
        <span>
          {{ application.spec.clientSecret }}
        </span>
      </div>
    </div>
    <template #footer>
      <VSpace>
        <VButton @click="modal?.close()">
          关闭
        </VButton>
      </VSpace>
    </template>
  </VModal>
</template>
