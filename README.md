# Energy Start

This application is aimed to replace Energy Star Portfolio Manager
to give a better experience for Building managers.

This follows the Energy Star spec as provided by their public 
documentation. Scores should be roughly accurate to theirs, however
we may not obtain weather data the same way, and as such our CDD and HDD
(_Cooling Degree Days/Heating Degree Days_) could be somewhat different but 
should not significantly deviate the score.

## Run frontend and backend with Docker

Install Docker Desktop and start it. From the repository root, create a .env file. 
It must contain the following variables (_replace "TOKEN" with your WorkOS ID_):

_If using your own domain, replace localhost and port with your domain_
```bash
VITE_APP_WORKOS_CLIENT_ID="TOKEN"
VITE_APP_REDIRECT_URI=http://localhost:5173/app
VITE_APP_API_URL=http://localhost:8080/api
```
Currently the app is designed around the 5173 port for frontend and 8080 port for 
backend, changing these could create issues

you should also build the `dockerfiles` located within the backend and frontend
files for distribution/deployment.

Then start both services with the following command within the directory that
you have your `compose.yaml` and `.env`:

```bash
docker compose up --build -d
```

In your WorkOS application settings, allow the redirect URL and CORS (Cross-origin
resource sharing)
`http://localhost:5173/app` or your own domain name used. 

You can open the frontend at <http://localhost:5173> and the backend API via
<http://localhost:8080/api>. 

The backend runs its normal authentication profile. Sign in through the
frontend and test an endpoint with a WorkOS bearer token in Postman. For
example, `GET http://localhost:8080/api/auth/me` returns the authenticated
user's ID. A request without a token should return 401. For property access,
test with two accounts: the owner can read their property; a different user
without access should receive 403. `GET /api/auth/me/profile` additionally
needs the configured `WORKOS_API_KEY` to retrieve profile data from WorkOS.

If login or requests fail, check that both sides use the same WorkOS client ID,
the redirect URL is allowed, Atlas accepts the connection, and ports 5173 and
8080 are free. `WORKOS_ISSUER` is optional unless your team's issuer differs
from the backend default. Do not enable the `local-test` profile for WorkOS
authentication checks.

# API's and Auxiliary Projects that are used:

Open-Meteo:
https://open-meteo.com/

Zippopotamus:
https://zippopotam.us/

