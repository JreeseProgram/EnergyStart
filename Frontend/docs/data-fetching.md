# Data fetching and state

[Documentation index](../README.md#documentation) · [Services and APIs](services-and-apis.md)

## Read path

For the property list, a route/component uses `useProperties` in [get-properties.api.ts](../src/features/portfolio/api/property/get-properties.api.ts). The hook reads `propertyService` from `Services`, builds query options with `portfolioKeys.properties.list(page)`, and calls `getProperties()`. The production service fetches the property collection, retrieves each rich property DTO and attempts a score report for each property. It validates the returned data before exposing it to the UI.

```text
route / component → query hook → service interface → selected implementation
                  → TanStack Query cache                 → authenticated API
```

The `page` argument participates in the query key; the current service method takes no page argument and fetches the collection. Do not infer server-side pagination from the key.

The shared [query configuration](../src/lib/react-query.ts) disables retries and window-focus refetching and sets a one-minute stale time for queries. Individual hooks can override options. Keys for portfolio data are centralized in [query-keys.ts](../src/features/portfolio/api/query-keys.ts). Include all inputs that distinguish results and use existing key factories for reads and invalidation.

The `createCell` helper handles pending, error, optional empty, and success states. Portfolio cells provide concrete examples; components can also consume TanStack Query results directly. Provide meaningful loading, failure and empty states for each user flow.

## Writes and cache reconciliation

For example, [useUpdateProperty](../src/features/portfolio/api/property/update-property.api.ts) calls the service mutation, disables retries, and invalidates the properties key prefix after success. It also invalidates on `PropertyUpdateRefreshError`: the PUT succeeded but response validation or the subsequent read failed. That error must not be presented as permission to repeat the write. Other mutations have their own invalidation needs; inspect the relevant hook, including [deletion reconciliation](../src/features/portfolio/api/portfolio/deletion-cache.ts), before changing related data.

Model server state through query hooks and service methods rather than issuing ad hoc HTTP requests in UI components. Validate operation inputs and external responses at the service boundary, and map provider formats into domain models. For operations that can succeed before a refresh fails, preserve that distinction in errors and UI behavior.

## Authentication and errors

[api-client.ts](../src/lib/api-client.ts) creates an Axios client using `VITE_APP_API_URL`. Once registered by the auth integration, the token provider supplies a bearer token for requests; the client also requests JSON and sends credentials. Responses resolve to their data. A missing or expired session produces a persistent sign-in notification; 403, network, server and other failures produce appropriate notifications and remain rejected for callers to handle. Cancelled requests do not produce a toast. A request is not automatically replayed after sign-in.

[AppProvider](../src/app/provider.tsx) creates a new query client and service bundle when the authenticated user changes, isolating session caches. Consult the specific hook and service for local error handling and do not assume a global toast replaces inline feedback.
