# Features and contributor verification

[Documentation index](../README.md#documentation) · [Architecture](architecture.md)

## Authentication

The [auth feature](../src/features/auth/) wraps WorkOS AuthKit behind `AuthService`. It maps the provider's user to the application model and supplies sign-in, registration and sign-out. App providers wait for authentication initialization, and the router protects app pages. The API client obtains access tokens through the auth integration; frontend environment values are public browser configuration, never backend secrets.

## Portfolio

The [portfolio feature](../src/features/portfolio/) owns property management and sharing, building uses, energy meters and readings, reports, and portfolio performance. The dashboard and property list lead to property pages for overview, building uses, meters, reports, sharing and settings. [Route paths](../src/config/paths.ts) and the router are the source of truth for URLs. Feature `api/` hooks connect these screens to service contracts and query caching; forms, models, cells, components and modals hold their respective UI and domain concerns.

Production portfolio services call the backend except that the list of generated reports is kept in memory for the current service instance. See [services and APIs](services-and-apis.md) for endpoint details and limitations.

## Test doubles and checks

The [test services provider](../src/testing/context/services-test.context.tsx) explicitly supplies `useTestServices()`: mock authentication plus in-memory portfolio services. The portfolio test store and fixtures support predictable test scenarios; they are not production persistence or a switch controlled by the API URL. Test data and behavior can differ from the backend, so use integration checks when verifying real authentication, transport, or backend behavior.

Existing tests live in [tests/](../tests/) and cover portfolio behaviors and selected UI flows. Consult individual test files for their setup and invocation; `package.json` currently has no frontend test script. From `Frontend/`, run `pnpm lint` and `pnpm build` before a PR, manually exercise the changed flow, and include verification notes and screenshots for UI changes. `pnpm typecheck` does not replace the project checks performed by `pnpm build`.

For data changes, check loading, empty and error states, validation, cache refresh after mutations, and the case where a write succeeds but its refresh fails when applicable. For authenticated changes, follow the README's backend setup and smoke check without exposing tokens.
