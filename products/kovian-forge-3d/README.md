# KOVIAN Forge 3D — Foundation

Browser-first 3D workspace foundation for the KOVIAN ecosystem.

## Current slice

- Three.js 0.186.x viewport
- Orbit camera controls
- GLB/GLTF import
- 250 MB client-side asset limit
- Extension allowlist
- Scene tree summary
- Resettable local scene
- Responsive desktop/tablet layout
- Explicit loading/error states

## Development

```bash
npm install
npm run dev
npm run typecheck
npm run build
```

## Boundary

This foundation is intentionally local-first. It does not yet claim persistence, authentication, cloud asset storage, export jobs, collaborative editing or KOVI AI execution. Those capabilities require explicit contracts and their own validation gates.

## Next gates

1. Add automated scene/asset validation tests.
2. Add drag-and-drop import and bounded worker processing.
3. Add GLTF/GLB metadata inspection.
4. Add project persistence boundary.
5. Add export pipeline with confirmation and audit events.
6. Add KOVI AI capability integration.
7. Run browser QA and performance profiling on desktop/tablet.
