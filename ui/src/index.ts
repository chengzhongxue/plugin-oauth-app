import { definePlugin } from '@halo-dev/ui-shared'
import { markRaw } from "vue";
import "uno.css";
import MaterialSymbolsVerifiedUserOutline from '~icons/material-symbols/verified-user-outline'

export default definePlugin({
  components: {},
  routes: [
    {
      parentName: 'Root',
      route: {
        path: '/oauth/applications',
        name: 'OAuthApplication',
        component: () => import('./views/Applications.vue'),
        meta: {
          title: 'OAuth 应用',
          permissions: ["plugin:oauth:app:view"],
          searchable: true,
          menu: {
            name: 'OAuth 应用',
            group: 'system',
            icon: markRaw(MaterialSymbolsVerifiedUserOutline),
            priority: 5,
          },
        },
      },
    },
  ],
  ucRoutes: [{
    parentName: "Root",
    route: {
      path: '/oauth/applications',
      name: 'UcOAuthApplication',
      component: () => import('./uc/UcApplications.vue'),
      meta: {
        title: 'OAuth 应用',
        permissions: ["uc:plugin:oauth:app:manage"],
        searchable: true,
        menu: {
          name: 'OAuth 应用',
          group: 'content',
          icon: markRaw(MaterialSymbolsVerifiedUserOutline),
          priority: 5,
        },
      },
    }
  }],
  extensionPoints: {},
})
