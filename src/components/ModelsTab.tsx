import React, { useState } from "react";
import { KeyRound, RefreshCw, Server, Sparkles } from "lucide-react";
import { fetchProviderModels } from "../runtime/aiProviders.ts";
import type { ProviderConfig, TierRoutingConfig } from "../runtime/aiProviders.ts";
import type { ModelSmartnessTier } from "../runtime/xmlProtocol.ts";
import type { GitHubConfig } from "./BuildTab.tsx";

interface ModelsTabProps {
  providers: ProviderConfig[];
  tierRouting: TierRoutingConfig;
  gitHubConfig: GitHubConfig;
  hasServerGeminiKey: boolean;
  onUpdateProvider: (id: string, patch: Partial<ProviderConfig>) => void;
  onUpdateTierRouting: (next: TierRoutingConfig) => void;
  onUpdateGitHubConfig: (next: GitHubConfig) => void;
  onNotify: (msg: string) => void;
}

export const ModelsTab: React.FC<ModelsTabProps> = ({
  providers,
  tierRouting,
  gitHubConfig,
  hasServerGeminiKey,
  onUpdateProvider,
  onUpdateTierRouting,
  onUpdateGitHubConfig,
  onNotify
}) => {
  const [fetchingId, setFetchingId] = useState<string | null>(null);

  const freeProviders = providers.filter((p) => p.isFreeZeroKey);
  const byokProviders = providers.filter((p) => !p.isFreeZeroKey);

  const handleFetchModels = async (provider: ProviderConfig) => {
    setFetchingId(provider.id);
    try {
      const models = await fetchProviderModels(provider);
      onUpdateProvider(provider.id, {
        availableModels: models,
        selectedModel: models[0] ?? provider.selectedModel
      });
      onNotify(`Fetched ${models.length} models from ${provider.displayName}`);
    } catch (err) {
      onNotify(
        `Fetch failed (${provider.displayName}): ${err instanceof Error ? err.message : "Error"}`
      );
    } finally {
      setFetchingId(null);
    }
  };

  const renderProviderCard = (p: ProviderConfig) => (
    <div
      key={p.id}
      className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-4 space-y-3"
    >
      <div className="flex items-center justify-between gap-2">
        <div>
          <h4 className="font-display text-sm font-bold text-[#E3E6F2]">{p.displayName}</h4>
          <p className="text-[11px] text-[#A9B2CC]">
            {p.isFreeZeroKey ? "Zero-Key Free Pool" : "BYOK / Local Endpoint"} ·{" "}
            <span className="font-mono">{p.enumName}</span>
          </p>
        </div>

        <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-[#E3E6F2]">
          <input
            type="checkbox"
            checked={p.enabled}
            onChange={(e) => onUpdateProvider(p.id, { enabled: e.target.checked })}
            className="h-4 w-4 accent-[#B3C5FF]"
          />
          Enabled
        </label>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <div>
          <label className="block text-[11px] font-medium text-[#A9B2CC]">Model ID</label>
          <div className="mt-1 flex gap-1.5">
            <input
              type="text"
              value={p.selectedModel}
              onChange={(e) => onUpdateProvider(p.id, { selectedModel: e.target.value })}
              list={`models-${p.id}`}
              className="min-w-0 flex-1 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 font-mono text-xs text-[#E3E6F2] focus:border-[#B3C5FF] focus:outline-none"
            />
            <datalist id={`models-${p.id}`}>
              {p.availableModels.map((m) => (
                <option key={m} value={m} />
              ))}
            </datalist>
            <button
              type="button"
              onClick={() => handleFetchModels(p)}
              disabled={fetchingId === p.id}
              className="inline-flex items-center gap-1 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-2.5 py-1.5 text-xs font-semibold text-[#B3C5FF] hover:bg-[#232A3E] disabled:opacity-40"
            >
              <RefreshCw className={`h-3 w-3 ${fetchingId === p.id ? "animate-spin" : ""}`} />
              Fetch
            </button>
          </div>
        </div>

        <div>
          <label className="block text-[11px] font-medium text-[#A9B2CC]">Base URL</label>
          <input
            type="text"
            value={p.baseUrl}
            onChange={(e) => onUpdateProvider(p.id, { baseUrl: e.target.value })}
            className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 font-mono text-xs text-[#E3E6F2] focus:border-[#B3C5FF] focus:outline-none"
          />
        </div>
      </div>

      {!p.isFreeZeroKey && (
        <div>
          <label className="block text-[11px] font-medium text-[#A9B2CC]">
            API Key {p.id === "gemini" && hasServerGeminiKey ? "(Server fallback ready)" : ""}
          </label>
          <input
            type="password"
            value={p.apiKey}
            onChange={(e) => onUpdateProvider(p.id, { apiKey: e.target.value })}
            placeholder={
              p.id === "gemini" && hasServerGeminiKey
                ? "Using server GEMINI_API_KEY unless overridden"
                : "Enter provider API key..."
            }
            className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 font-mono text-xs text-[#E3E6F2] placeholder-[#A9B2CC]/60 focus:border-[#B3C5FF] focus:outline-none"
          />
        </div>
      )}

      <div className="flex flex-wrap items-center gap-1.5 pt-1">
        <span className="mr-1 text-[11px] text-[#A9B2CC]">Tier Override:</span>
        {(["AUTO", "ARCHITECT", "BUILDER", "WORKER"] as const).map((tier) => {
          const active = (p.tierOverride ?? "AUTO") === tier;
          return (
            <button
              key={tier}
              type="button"
              onClick={() =>
                onUpdateProvider(p.id, {
                  tierOverride: tier === "AUTO" ? null : (tier as ModelSmartnessTier)
                })
              }
              className={`whitespace-nowrap shrink-0 rounded-lg px-2.5 py-1 text-[11px] font-semibold transition ${
                active
                  ? "bg-[#283F8C] text-[#DBE2FF]"
                  : "border border-[#2B3248] bg-[#1B2132] text-[#A9B2CC] hover:text-[#E3E6F2]"
              }`}
            >
              {tier}
            </button>
          );
        })}
      </div>
    </div>
  );

  return (
    <div className="h-full overflow-y-auto p-4 sm:p-6">
      <div className="mx-auto max-w-5xl space-y-6">
        {/* Tier Routing */}
        <section className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[#B3C5FF]" />
              <h2 className="font-display text-base font-bold text-[#E3E6F2]">
                Tier Routing & Smartness Pool
              </h2>
            </div>
            <label className="inline-flex cursor-pointer items-center gap-2 text-xs font-medium text-[#E3E6F2]">
              <input
                type="checkbox"
                checked={tierRouting.singleModelMode}
                onChange={(e) =>
                  onUpdateTierRouting({ ...tierRouting, singleModelMode: e.target.checked })
                }
                className="h-4 w-4 accent-[#B3C5FF]"
              />
              Single-Model Mode
            </label>
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-3">
            {tierRouting.singleModelMode ? (
              <div className="sm:col-span-3">
                <label className="block text-xs text-[#A9B2CC]">Primary Provider</label>
                <select
                  value={tierRouting.singleModelProviderId}
                  onChange={(e) =>
                    onUpdateTierRouting({
                      ...tierRouting,
                      singleModelProviderId: e.target.value
                    })
                  }
                  className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 text-xs text-[#E3E6F2]"
                >
                  {providers.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.displayName} ({p.selectedModel})
                    </option>
                  ))}
                </select>
              </div>
            ) : (
              <>
                <div>
                  <label className="block text-xs text-[#A9B2CC]">Architect Tier</label>
                  <select
                    value={tierRouting.architectProviderId}
                    onChange={(e) =>
                      onUpdateTierRouting({ ...tierRouting, architectProviderId: e.target.value })
                    }
                    className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 text-xs text-[#E3E6F2]"
                  >
                    {providers.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.displayName}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs text-[#A9B2CC]">Builder Tier</label>
                  <select
                    value={tierRouting.builderProviderId}
                    onChange={(e) =>
                      onUpdateTierRouting({ ...tierRouting, builderProviderId: e.target.value })
                    }
                    className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 text-xs text-[#E3E6F2]"
                  >
                    {providers.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.displayName}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs text-[#A9B2CC]">Worker Tier</label>
                  <select
                    value={tierRouting.workerProviderId}
                    onChange={(e) =>
                      onUpdateTierRouting({ ...tierRouting, workerProviderId: e.target.value })
                    }
                    className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 text-xs text-[#E3E6F2]"
                  >
                    {providers.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.displayName}
                      </option>
                    ))}
                  </select>
                </div>
              </>
            )}
          </div>
        </section>

        {/* GitHub Connection */}
        <section className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-5">
          <div className="flex items-center gap-2">
            <KeyRound className="h-4 w-4 text-[#6FE0C2]" />
            <h2 className="font-display text-base font-bold text-[#E3E6F2]">
              GitHub Actions Connection
            </h2>
          </div>
          <div className="mt-4 grid gap-3 sm:grid-cols-3">
            <div>
              <label className="block text-xs text-[#A9B2CC]">Repository (owner/repo)</label>
              <input
                type="text"
                value={gitHubConfig.repoSlug}
                onChange={(e) =>
                  onUpdateGitHubConfig({ ...gitHubConfig, repoSlug: e.target.value })
                }
                placeholder="username/my-android-app"
                className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 font-mono text-xs text-[#E3E6F2]"
              />
            </div>
            <div>
              <label className="block text-xs text-[#A9B2CC]">Branch</label>
              <input
                type="text"
                value={gitHubConfig.branch}
                onChange={(e) =>
                  onUpdateGitHubConfig({ ...gitHubConfig, branch: e.target.value })
                }
                placeholder="main"
                className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 font-mono text-xs text-[#E3E6F2]"
              />
            </div>
            <div>
              <label className="block text-xs text-[#A9B2CC]">GitHub PAT (repo + workflow)</label>
              <input
                type="password"
                value={gitHubConfig.pat}
                onChange={(e) => onUpdateGitHubConfig({ ...gitHubConfig, pat: e.target.value })}
                placeholder="ghp_..."
                className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 font-mono text-xs text-[#E3E6F2]"
              />
            </div>
          </div>
        </section>

        {/* Zero-Key Free Pool */}
        <section className="space-y-3">
          <div className="flex items-center gap-2">
            <Server className="h-4 w-4 text-[#6FE0C2]" />
            <h3 className="font-display text-sm font-bold text-[#E3E6F2]">
              Zero-Key Free AI Providers (Synced from AiModels.kt)
            </h3>
          </div>
          <div className="grid gap-3 md:grid-cols-2">{freeProviders.map(renderProviderCard)}</div>
        </section>

        {/* BYOK & Local Endpoints */}
        <section className="space-y-3 pb-6">
          <h3 className="font-display text-sm font-bold text-[#E3E6F2]">
            BYOK & Local Endpoints
          </h3>
          <div className="grid gap-3 md:grid-cols-2">{byokProviders.map(renderProviderCard)}</div>
        </section>
      </div>
    </div>
  );
};
