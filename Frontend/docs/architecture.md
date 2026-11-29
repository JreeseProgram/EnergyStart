# Frontend architecture and standards

[Documentation index](../README.md#documentation)

## Application structure

Energy Start is a React and TypeScript single-page application built with Vite. `src/main.tsx` mounts the app and theme provider; [app providers](../src/app/provider.tsx) compose WorkOS, session-scoped services, TanStack Query, loading and error boundaries, and notifications. The [router](../src/app/router.tsx) loads public and protected pages, with route paths centralized in [paths.ts](../src/config/paths.ts).

```text
src/
  app/          providers, router, route pages
  features/     auth and portfolio domain code
  components/   shared layouts, navigation, UI primitives and errors
  config/       environment and route paths
  context/      service context and provider
  hooks/        shared hooks and production service composition
  lib/          API, query and external-library integration
  models/       shared domain models
  testing/      shared test service composition
```

A feature owns its models, service contracts, integrations, query hooks, and UI. Portfolio's `api/` contains query and mutation hooks; its `services/` contains both contracts and HTTP implementations. Auth's WorkOS implementation lives in `infrastructure/`. Test implementations live under each feature's `testing/` directory. Organize new code around its responsibility rather than assuming every feature has identical folders.

## Dependencies and boundaries

Feature code may use its own feature and shared modules, but **must not import another feature**, including types. ESLint's `import-x/no-restricted-paths` enforces this boundary. Move truly shared, domain-neutral code into an appropriate shared directory; do not bypass the rule through shared re-exports. Compose features at the app level.

Service interfaces define application-facing operations; implementations adapt external providers or test data to those contracts. [Services](../src/context/services.context.tsx) provides the selected bundle, assembled by [useServices](../src/hooks/use-services.ts). Feature hooks consume the interface from context instead of constructing an HTTP client. See [services and APIs](services-and-apis.md) for the actual implementations.

## Working conventions

- Add feature behavior under `src/features/<feature>/` and compose route pages in `src/app/routes/`; keep route paths in `src/config/paths.ts`.
- Use `@/` for imports from `src/`. Reuse shared components and `src/components/ui/`; keep styling tokens in `src/index.css`.
- Define domain schemas with Zod and derive types where appropriate. Validate untrusted data at integration boundaries; TypeScript alone does not validate network responses. Inspect existing implementations for provider-specific mapping.
- For tables, keep the primary row action visible; put secondary actions in an accessible, row-specific trailing menu. Mount dialogs outside dropdown content and preserve keyboard focus. The meter table is the reference.
- Use `Credenza` for portfolio overlays: it presents a drawer on small screens and a dialog on larger screens. Use its matching parts and handle APIs, following existing portfolio examples.
- Use pnpm for dependency changes and commit both the manifest and lockfile. Run lint and build, check affected flows manually, and include verification notes and screenshots for UI changes.

ESLint enforces the cross-feature boundary and configured TypeScript/React rules. Other points above are contributor conventions; they are not all mechanically enforced. The README contains setup and commands.

## Adding a feature or operation

1. Put domain models, UI, and service interfaces with the owning feature; add a route and path when needed.
2. Implement the contract for the external integration, validate input and responses, and register it in the `Services` type and production bundle. Add a test implementation when useful.
3. Add query or mutation hooks with stable keys and appropriate cache reconciliation. Use existing cells for query states where suitable.
4. Exercise the affected flow and its failure states. See [data fetching](data-fetching.md) and [features and testing](features-and-testing.md).
