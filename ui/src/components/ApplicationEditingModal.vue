<script lang="ts" setup>
import {
  Toast,
  VButton,
  VModal,
  VSpace,
} from "@halo-dev/components";
import { useQueryClient } from "@tanstack/vue-query";
import { onMounted, ref } from "vue";
import {
  type Application,
  type ApplicationRequest,
} from '@/api/generated'
import { oauthAppApiClient, oauthAppUcApiClient } from '@/api'
import ApplicationViewModal from "@/components/ApplicationViewModal.vue";

const props = withDefaults(
  defineProps<{
    application?: Application;
    uc?: boolean;
  }>(),
  {
    application: undefined,
    uc: false,
  }
);

const emit = defineEmits<{
  (event: "close"): void;
}>();

const queryClient = useQueryClient();

const formState = ref<ApplicationRequest>({
  displayName: "",
  website: "",
  description: "",
  redirectUri: "",
});

const saving = ref(false);
const modal = ref<InstanceType<typeof VModal> | null>(null);
const applicationView = ref<Application>();
const applicationViewModal = ref(false);

const isUpdateMode = !!props.application;

const modalTitle = props.application
  ? '编辑OAuth 应用'
  : '新增OAuth 应用';


const handleSave = async () => {
  try {
    saving.value = true;
    
    if (isUpdateMode) {
      props.uc ? await oauthAppUcApiClient.application.updateMyApplication({
        name: props.application.metadata.name,
        applicationRequest: formState.value,
      }) : await oauthAppApiClient.application.updateApplication({
        name: props.application.metadata.name,
        applicationRequest: formState.value,
      });
    } else {
      const { data } = props.uc ? await oauthAppUcApiClient.application.createMyApplication({
        applicationRequest: formState.value,
      }) : await oauthAppApiClient.application.createApplication({
        applicationRequest: formState.value,
      });
      applicationView.value = data;
    }
    if (props.uc) {
      queryClient.invalidateQueries({ queryKey: ["uc:oauth:applications"] });
    }else {
      queryClient.invalidateQueries({ queryKey: ["oauth:applications"] });
    }
    
    
    if (!isUpdateMode) {
      applicationViewModal.value = true;
    }else {
      modal.value?.close();
    }

    Toast.success('保存成功');
  } catch (e) {
    console.error("Failed to create application", e);
  } finally {
    saving.value = false;
  }
};

function applicationClose() {
  applicationViewModal.value = false,
    setTimeout( () => {
        modal.value?.close()
      }
      , 200)
}

onMounted(() => {
  if (props.application) {
    formState.value.displayName = props.application.spec.displayName;
    formState.value.website = props.application.spec.website;
    formState.value.description = props.application.spec.description;
    formState.value.redirectUri = props.application.spec.redirectUri;
  }
});

</script>
<template>
  <VModal
    ref="modal"
    :centered="false"
    :title="modalTitle"
    :width="550"
    @close="emit('close')"
  >
    <FormKit
      id="application-form"
      type="form"
      name="application-form"
      :config="{ validationVisibility: 'submit' }"
      @submit="handleSave"
    >
      <template v-if="isUpdateMode">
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
      </template>
      <FormKit
        v-model="formState.displayName"
        name="displayName"
        label="名称"
        type="text"
        validation="required|length:0,50"
      ></FormKit>
      <FormKit
        v-model="formState.website"
        name="website"
        label="应用主页"
        type="url"
        validation="required"
      ></FormKit>
      <FormKit
        v-model="formState.description"
        name="description"
        label="应用描述"
        type="textarea"
        validation="length:0,200"
      ></FormKit>
      <FormKit
        v-model="formState.redirectUri"
        name="redirectUri"
        label="回调地址"
        type="url"
        validation="required"
      ></FormKit>
    </FormKit>
    <template #footer>
      <div class=":uno: flex justify-between">
        <VSpace>
          <VButton
            :loading="saving"
            type="secondary"
            @click="$formkit.submit('application-form')"
          >
            提交
          </VButton>
        </VSpace>
        <VButton @click="modal?.close()">
          关闭
        </VButton>
      </div>
    </template>
  </VModal>
  <ApplicationViewModal
    v-if="applicationView && applicationViewModal"
    :application="applicationView"
    @close="applicationClose"
  />
</template>
