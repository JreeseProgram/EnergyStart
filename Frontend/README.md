# Energy Start frontend

Energy Start helps building managers track building portfolios and energy use.
This frontend is a React single-page application organized around features.

## Quick start

Use **Node.js 22.12+** and **pnpm**. From the repository root:

```bash
cd Frontend
pnpm install --frozen-lockfile
```

### Environment variables

From `Frontend/`, copy the example file for your first setup:

```bash
cp .env.example .env.local
```

If `.env.local` already exists, edit it instead of copying over it.
Log into the [WorkOS dashboard](https://dashboard.workos.com/), select the team's
development environment, and open the frontend application under **Applications**.
Copy its **Client ID** into `VITE_APP_WORKOS_CLIENT_ID` in `.env.local`.
See [WorkOS application settings](https://workos.com/docs/authkit/applications) for
client IDs and redirect URI configuration.

```dotenv
VITE_APP_WORKOS_CLIENT_ID=client_replace_with_team_client_id
VITE_APP_REDIRECT_URI=http://localhost:5173/app
VITE_APP_API_URL=http://localhost:8080/api
```

Confirm the redirect URI is allowed for that WorkOS application. Ask a Landry for
dashboard access if needed, although he should place in Discord for everyone. These values are exposed to the browser; use a client ID,
never an API key. [Environment configuration](src/config/env.ts) validates these
settings; all three values are required and have no defaults.

### Start the development server

```bash
pnpm dev
```

The default address is `http://localhost:5173`. Keep the local URL consistent with
the configured authentication redirect. Restart Vite after changing `.env.local`.

## Run with the authenticated backend

Use **Java 21** and a running MongoDB instance (local or a development database).
From the repository root, start the backend in a separate terminal:

```bash
cd Backend/prod
export MONGODB_URI='mongodb://localhost:27017/energystart'
export WORKOS_CLIENT_ID='client_replace_with_team_client_id'
export FRONTEND_ORIGIN='http://localhost:5173'
./mvnw spring-boot:run
```

On Windows PowerShell, set variables with `$env:NAME = 'value'` and run
`.\mvnw.cmd spring-boot:run`. Supply these variables in the backend process environment;
Spring does not automatically load the frontend's `.env.local`.

`WORKOS_CLIENT_ID` must match `VITE_APP_WORKOS_CLIENT_ID`. The backend defaults to
issuer `https://api.workos.com/user_management/<WORKOS_CLIENT_ID>`; set
`WORKOS_ISSUER` only if the team's WorkOS environment uses a different issuer.
For `/api/auth/me/profile`, also supply `WORKOS_API_KEY` in the backend environment.
That secret is not needed for `/api/auth/me` and must never appear in a `VITE_`
variable or a committed file.

Start the frontend with `pnpm dev` from `Frontend/`. Its API URL must be
`VITE_APP_API_URL=http://localhost:8080/api`. Keep port 5173 available; if using
another port, update the frontend redirect URI, WorkOS allowed redirect URI,
and backend `FRONTEND_ORIGIN` together. The origin must include scheme, host,
and port, without a trailing slash.

Use the normal backend profile for authentication checks. The `local-test`
profile bypasses authentication and cannot verify this integration. The production service bundle uses WorkOS authentication and backend portfolio
API implementations selected in `src/hooks/use-services.ts`. The test provider
explicitly supplies in-memory test services; there is no runtime mock/real switch.
Generated report history is held in memory for the current service instance.

### Authentication smoke check

With both apps running, sign in through the frontend. Use this temporary browser DevTools check on the frontend page to exercise the
shared API client without adding a production diagnostic route:

```js
const { api } = await import('/src/lib/api-client.ts')
await api.get('/auth/me') // Returns { userId: ... } for the signed-in WorkOS user.
```

Do not print or copy access tokens. Confirm the returned user ID matches the
signed-in account. Check rejection independently from that same frontend page:

```js
await fetch('http://localhost:8080/api/auth/me').then(r => r.status) // 401
await fetch('http://localhost:8080/api/auth/me', {
  headers: { Authorization: 'Bearer invalid-test-token' },
}).then(r => r.status) // 401; its OPTIONS preflight should succeed.
```

In the Network panel, confirm the preflight allows the frontend origin and
Authorization header. A `401` from the shared client shows a persistent,
dismissible session-expired message with a **Sign in** action; it does not
redirect or replay the failed request. A temporary token-fetch failure asks the
user to retry without claiming the session has expired. A `403` shows a permission
message; network and server failures show retry guidance. Cancelled requests
produce no toast.

### Troubleshooting

- **Missing API_URL:** use `VITE_APP_API_URL`, not `VITE_API_URL`, and restart Vite.
- **CORS/network error:** confirm the backend is running and `FRONTEND_ORIGIN`
  exactly matches the frontend URL, including `localhost` versus `127.0.0.1`.
- **401 while signed in:** check matching WorkOS client IDs, issuer configuration,
  token expiration, and backend access to WorkOS signing keys. Use **Sign in**
  to authenticate again. Do not enable `local-test` to hide the failure.
- **404:** check that the API base URL includes `/api` exactly once.
- **Profile lookup fails:** configure the backend-only `WORKOS_API_KEY`; verify
  basic authentication separately with `/api/auth/me`.
- **Portfolio data fails to load:** confirm the backend, database, authentication,
  and API URL are configured and inspect the failing request in the Network panel.

## Technologies and libraries

| Technology                         | Purpose here                                                                                     |
| ---------------------------------- | ------------------------------------------------------------------------------------------------ |
| React + TypeScript                 | UI components, hooks, and static types.                                                          |
| Vite                               | Local development server and production bundling.                                                |
| React Router                       | Page routing, lazy-loaded routes, and protected app routes.                                      |
| TanStack Query                     | Async queries, mutations, and caching.                                                           |
| WorkOS AuthKit                     | Hosted sign-in/sign-up and authentication state.                                                 |
| Zod                                | Runtime validation and TypeScript types for models and configuration.                            |
| shadcn/ui + Base UI + Tailwind CSS | Shared UI components, interaction primitives, and styling.                                       |
| Supporting UI libraries            | Recharts for charts, TanStack Table for tables, dnd-kit for drag-and-drop, and Lucide for icons. |
| ESLint + Prettier                  | Code checks and consistent formatting.                                                           |

See [package.json](package.json) for the full dependency list and scripts.

## Documentation

- [Architecture and standards](docs/architecture.md) — structure, boundaries, conventions, and adding features.
- [Data fetching](docs/data-fetching.md) — query and mutation flows, caching, authentication, and errors.
- [Services and APIs](docs/services-and-apis.md) — contracts, production implementations, endpoints, and integration details.
- [Features and contributor verification](docs/features-and-testing.md) — auth, portfolio, test doubles, and checks.

## Working on the frontend

- Add domain behavior under `src/features/<feature>/`; compose pages in `src/app/routes/`.
- Keep feature boundaries strict: no imports from other feature folders, even for types.
- Keep shared UI in `src/components/` and reuse the existing `src/components/ui/` primitives.
- Put external integration code behind feature service contracts and wire it through context.
- Use `@/` imports for `src/`, such as `import { Button } from "@/components/ui/button"`.
- Keep route paths in `src/config/paths.ts` and styling tokens in `src/index.css`.
- Use pnpm for dependency changes and commit `package.json` with `pnpm-lock.yaml`.

Run these commands from `Frontend/`:

| Command        | Purpose                                                             |
| -------------- | ------------------------------------------------------------------- |
| `pnpm dev`     | Start the development server.                                       |
| `pnpm lint`    | Run ESLint.                                                         |
| `pnpm build`   | Check TypeScript projects with `tsc -b`, then generate `dist/`.     |
| `pnpm preview` | Serve the most recent production build locally.                     |
| `pnpm format`  | Rewrite TypeScript files using Prettier; review the resulting diff. |

Before opening a PR, run lint and build, manually check the affected flow, and include
brief verification notes (plus screenshots for UI changes). Report existing blockers
separately from issues introduced by your change.

The `pnpm typecheck` script uses `tsc --noEmit` at the solution-level config and does not replace the
project checks performed by `pnpm build`.

### Table actions

Keep the primary row action visible with a text label (for example, **Add reading**). Group secondary actions in a trailing vertical three-dot menu with a row-specific accessible label, such as “Actions for Main meter.” Use plain text for entity names when the row menu already provides the detail or history action. If a name is linked, give it an unmistakable link affordance. Tables without row actions do not need a menu. Page-level creation actions stay in the page header.

Mount dialogs outside dropdown content, preserve keyboard focus when opening and closing them, and explain disabled actions with visible text. Meter rows are the reference implementation; apply this convention when adding or revising other tables.

### Responsive overlays

Use `Credenza` and its matching parts from `@/components/ui/credenza` for
portfolio modals. It renders a bottom drawer below 768px and a dialog above
that breakpoint. The presentation stays fixed until the closing animation
finishes, preserving drafts when the viewport changes. Use `dialogClassName`
on `CredenzaContent` for desktop widths and `className` for shared content
styles. Use `createCredenzaHandle<T>()` for detached triggers and payloads.
Controlled roots retain ownership of dismissal; uncontrolled roots can veto
Escape, outside presses, or swipes with `eventDetails.cancel()`.
