# REST API

The backend exposes a JSON REST API under `/api`. The full, always up-to-date reference is generated from the code
with [springdoc-openapi](https://springdoc.org/) (decision D30 in [`decisions.md`](decisions.md)):

| What                         | URL (app running on port 8080)                 |
|------------------------------|------------------------------------------------|
| Swagger UI (try the calls)   | <http://localhost:8080/swagger-ui.html>        |
| OpenAPI 3 document (JSON)    | <http://localhost:8080/v3/api-docs>            |
| OpenAPI 3 document (YAML)    | <http://localhost:8080/v3/api-docs.yaml>       |

It works the same with `docker compose up --build` and with the backend started from `backend/` in `dev`.
This page is the overview; the parameters, bodies and response schemas of every endpoint are in Swagger UI.

## Sessions and how to try protected endpoints

Login is email + password with a server session (D1, D2): `POST /api/auth/login` and `POST /api/auth/register` set the
`JSESSIONID` cookie, and every later call sends it. In Swagger UI:

1. Open `Authentication` → `POST /api/auth/register` (or `/login`) → **Try it out** → **Execute**.
2. The browser keeps the cookie, so the protected endpoints (marked with a lock) now work from the same page.
3. `POST /api/auth/logout` ends the session.

Without a session, protected endpoints answer `401` (never a redirect, D12).

## Errors

Every error is JSON with a `message` (D11). Validation errors add one message per field:

```json
{ "message": "Invalid data", "errors": { "email": "Enter a valid email address" } }
```

| Status | When                                                                 |
|--------|----------------------------------------------------------------------|
| 400    | Invalid data (validation, not an MP4, text too long, bad id)          |
| 401    | No session, or wrong email / password on login                        |
| 403    | Editing or deleting a video of another user                           |
| 404    | The video, comment or user doesn't exist                              |
| 409    | Register with an email or username that is already used               |
| 413    | Uploaded file bigger than 100 MB                                       |
| 500    | The video file could not be saved (details only in the server log)     |

## Endpoints

🔒 = needs a session.

### Authentication (US-01, US-02)

| Method | Path                  | Description                                  |
|--------|-----------------------|----------------------------------------------|
| POST   | `/api/auth/register`  | Create an account and sign in (201)          |
| POST   | `/api/auth/login`     | Sign in                                      |
| GET    | `/api/auth/me` 🔒     | Current user                                 |
| POST   | `/api/auth/logout` 🔒 | Sign out (204)                               |

### Videos (US-04 to US-08, US-11)

| Method | Path                       | Description                                                    |
|--------|----------------------------|----------------------------------------------------------------|
| GET    | `/api/videos?q=&page=&size=` | Catalog in pages; with `q`, search ordered by relevance       |
| GET    | `/api/videos/{id}`         | Video details                                                  |
| GET    | `/api/videos/mine` 🔒      | Videos uploaded by the signed-in user                          |
| POST   | `/api/videos` 🔒           | Upload an MP4 (multipart: `file`, `title`, `description`, `tags`, `category`) |
| PUT    | `/api/videos/{id}` 🔒      | Edit title, description, tags and category (owner only)        |
| DELETE | `/api/videos/{id}` 🔒      | Delete the video and its files (owner only)                    |
| POST   | `/api/videos/{id}/views`   | Count a view (public, sent by the watch page)                  |

### Comments (US-09, US-10)

| Method | Path                                 | Description                               |
|--------|--------------------------------------|-------------------------------------------|
| GET    | `/api/videos/{videoId}/comments`     | Comments with replies and likes           |
| POST   | `/api/videos/{videoId}/comments` 🔒  | Comment on a video                        |
| POST   | `/api/comments/{commentId}/replies` 🔒 | Reply to a comment (one level)          |
| PUT    | `/api/comments/{commentId}/like` 🔒  | Like a comment (idempotent)               |
| DELETE | `/api/comments/{commentId}/like` 🔒  | Remove the like (idempotent)              |

### Users (US-03)

| Method | Path                        | Description                                    |
|--------|-----------------------------|------------------------------------------------|
| GET    | `/api/users/{id}`           | Public profile                                 |
| GET    | `/api/users/{id}/avatar`    | Avatar image (404 without avatar)              |
| GET    | `/api/users/{id}/videos`    | Videos uploaded by the user                    |
| PUT    | `/api/users/me` 🔒          | Edit my description                            |
| PUT    | `/api/users/me/avatar` 🔒   | Change my avatar (multipart `file`)            |
| DELETE | `/api/users/me/avatar` 🔒   | Remove my avatar                               |

### Analytics (US-11) and watch history

| Method | Path                         | Description                                 |
|--------|------------------------------|---------------------------------------------|
| GET    | `/api/analytics` 🔒          | Views, comments and likes of my videos      |
| GET    | `/api/history?page=&size=` 🔒 | My watch history, last watched first       |
| PUT    | `/api/history/{videoId}` 🔒  | Add a video to my history                   |
| DELETE | `/api/history/{videoId}` 🔒  | Remove a video from my history              |
| DELETE | `/api/history` 🔒            | Clear my history                            |

## Media files (not part of the REST API)

Videos, thumbnails and the metadata of the video store are static files under `/media/**` (from
`ENV_PROTUBE_STORE_DIR`): `/media/{fileKey}.mp4`, `/media/{fileKey}.webp`. `fileKey` comes in every video of the API.

## Documenting a new endpoint

Add to the controller method:

* `@Operation(summary = "...", description = "...")` — what it does, in one line plus details if needed.
* One `@ApiResponse(responseCode = "...", description = "...")` per status it can answer.
* `@SecurityRequirement(name = OpenApiConfig.SESSION)` if it needs a session (also add it to `SecurityConfig`).
* `@Tag` on the class if it is a new controller.

`ApiDocsTest` checks that the document is served and that the main paths are in it; add the new path there.
The frontend side of each call is documented with JSDoc in `frontend/src/*Api.ts`.
