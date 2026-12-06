import { WorkerEntrypoint } from "cloudflare:workers";
import app, { scheduled, __voidCollectPrerenderPaths, __voidRenderStaticNotFound, __voidHandleInternalRoute, __withRawEnv } from 'virtual:void-routes';
import { withRuntimeEnv } from "C:\\Users\\greeffer\\Projects\\project-photon\\node_modules\\.pnpm\\void@1.13.1_@types+node@26._ec658c3d17654d7a976d8ecc5f907426\\node_modules\\void\\dist\\runtime\\env\\runtime.mjs";
import { filterInternalBindings as __filterBindings, createWorkerFetch as __createWorkerFetch } from "C:\\Users\\greeffer\\Projects\\project-photon\\node_modules\\.pnpm\\void@1.13.1_@types+node@26._ec658c3d17654d7a976d8ecc5f907426\\node_modules\\void\\dist\\runtime\\routing\\index.mjs";
const __filterInternalBindings = (env) => __filterBindings(env, ["__VOID_","__PROJECT_"], []);
import { createAssetFallback as __createAssetFallback } from "C:\\Users\\greeffer\\Projects\\project-photon\\node_modules\\.pnpm\\void@1.13.1_@types+node@26._ec658c3d17654d7a976d8ecc5f907426\\node_modules\\void\\dist\\runtime\\routing\\index.mjs";
const serveWithAssets = __createAssetFallback({"assetsDir":"assets","serveSpaFallback":false,"notFound":"none"});

const __voidFetch = __createWorkerFetch({
    app, assets: serveWithAssets, withRawEnv: __withRawEnv, withRuntimeEnv,
    staticNotFound: __voidRenderStaticNotFound,
    filterBindings: __filterInternalBindings,
    internalRoute: __voidHandleInternalRoute,
    collectPrerenderPaths: __voidCollectPrerenderPaths
  });
async function handleScheduled(controller, env, ctx) {
  const userEnv = __filterInternalBindings(env);
  return withRuntimeEnv(env, () => scheduled(controller, userEnv, ctx));
}







export default class extends WorkerEntrypoint {
  async fetch(request) { return __voidFetch(request, this.env, this.ctx); }
  async scheduled(controller) { return handleScheduled(controller, this.env, this.ctx); }
}