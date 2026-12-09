import type { IntegrationManifest } from "./integration-manifest.js";

export class IntegrationRegistry {
  private readonly manifests = new Map<string, IntegrationManifest>();

  register(manifest: IntegrationManifest): void {
    if (this.manifests.has(manifest.id)) {
      throw new Error(`Integration already registered: ${manifest.id}`);
    }
    this.manifests.set(manifest.id, manifest);
  }

  replace(manifest: IntegrationManifest): void {
    this.manifests.set(manifest.id, manifest);
  }

  get(id: string): IntegrationManifest | undefined {
    return this.manifests.get(id);
  }

  list(category?: IntegrationManifest["category"]): IntegrationManifest[] {
    const values = [...this.manifests.values()];
    return category ? values.filter((item) => item.category === category) : values;
  }

  has(id: string): boolean {
    return this.manifests.has(id);
  }
}
