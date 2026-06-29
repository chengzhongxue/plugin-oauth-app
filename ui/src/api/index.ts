import {
  ApplicationV1alpha1Api,
  ConsoleApiOauthappKunkunyuComV1alpha1ApplicationApi, UcApiOauthappKunkunyuComV1alpha1ApplicationApi
} from '@/api/generated'
import { axiosInstance } from '@halo-dev/api-client'

const oauthAppCoreApiClient = {
  application: new ApplicationV1alpha1Api(undefined, "", axiosInstance),

}

const oauthAppApiClient = {
  application: new ConsoleApiOauthappKunkunyuComV1alpha1ApplicationApi(undefined, "", axiosInstance),
}

const oauthAppUcApiClient = {
  application: new UcApiOauthappKunkunyuComV1alpha1ApplicationApi(undefined, "", axiosInstance),
}


export { oauthAppCoreApiClient, oauthAppApiClient, oauthAppUcApiClient};
