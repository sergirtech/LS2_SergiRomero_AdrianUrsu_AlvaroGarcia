# Project status

Update this file when a step is finished. Last update: 2026-12-11.

## Epic 1 — Authentication (US-01, US-02) · merged to `main` (#2)

Prompt: [`prompts/02-auth-register-login.md`](../prompts/02-auth-register-login.md). Decisions:
[`decisions.md`](decisions.md). Acceptance criteria: R1–R3 = US-01, L1–L3 = US-02 (see `REQUIREMENT.md`).

| Step | Task                                                                       | Criteria   | Status           |
|------|----------------------------------------------------------------------------|------------|------------------|
| B1   | Dependencies (added per step: `spring-security-crypto` in B3, validation in B4, security starter in B5) | base | done             |
| B2   | `model/User` + `repository/UserRepository` + `UserRepositoryTest`          | R1, R2     | done (committed) |
| B3   | `AuthService.register` (normalize, duplicates, BCrypt) + `SecurityConfig` `PasswordEncoder` + `AuthServiceTest` | R1, R2 | done (committed) |
| B4   | DTOs with Bean Validation (`controller/dto/`) + `ApiExceptionHandler` (400/409) + tests | R2, R3 | done (committed) |
| B5   | Spring Security: `AppUserDetailsService`, filter chain, 401, logout, session | L1–L3     | done (committed) |
| B6   | `AuthController` (`/api/auth/register`, `/login`, `/me`, `/logout`)        | all        | done (committed) |
| B7   | CORS with credentials in `MvcConfig`                                       | L1, L3     | done (committed) |
| B8   | Remaining backend tests, JaCoCo thresholds                                 | DoD        | done (committed) |
| F1   | `react-router`, routes `/login`, `/register`                               | R1, L1     | done             |
| F2   | `useAuth` hook                                                             | R1, L1–L3  | done             |
| F3   | `RegisterPage` with client-side validation                                 | R1–R3      | done             |
| F4   | `LoginPage`                                                                | L1, L2     | done             |
| F5   | `Navbar` signed-in state + sign out                                        | L1, L3     | done             |
| F6   | Frontend tests                                                             | DoD        | done             |
| C1   | Manual end-to-end check of R1–R3 and L1–L3                                 | all        | done             |
| C2   | Prompt approved, PR reviewed, squash merge                                 | DoD        | done (#2)        |

Known follow-ups:
* Commits so far on the branch don't follow Conventional Commits; the PR title must
  (`feat(auth): user registration and login (US-01, US-02)`), since it becomes the squash commit.
* NFR-01: `prod` persists in PostgreSQL 16 (schema via `ddl-auto=update`). Checked by hand: a user registered in
  `prod` can still log in after a backend restart. No migrations (Flyway) yet. `dev` still uses in-memory H2.
* NFR-03: done. `docker compose up --build` starts `db` (PostgreSQL) and `app` (the `prod` jar with the SPA inside)
  on http://localhost:8080 with no `.env` or manual steps (demo defaults, `docs/decisions.md` D21, pending team
  confirmation). Checked on a clean volume: SPA, `/api/videos`, `/media`, register, restart, login.
* ~~In prod (SPA inside the jar) a reload on `/login` or `/register` returned 404~~: fixed. `IndexController` returns
  `index.html` for every frontend route (`/login`, `/register`, `/watch/**`, `/profile/**`, `/upload`, `/my-videos`,
  `/analytics`, `/history`, `/users/**`) and `SpaRoutesTest` checks them with the real security chain. Every new
  frontend route must be added there.

## Epic 3 — Video catalog (US-04) · on `main` (arrived with #8)

Prompt: [`prompts/04-video-catalog.md`](../prompts/04-video-catalog.md). Decision: D21 in
[`decisions.md`](decisions.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain `Video`, `PageResult`, `VideoNotFoundException`; ports `ListVideosUseCase`, `GetVideoUseCase`, `ImportVideosUseCase`, `VideoRepository`, `VideoMetadataSource` | done |
| B2   | `VideoService` (clamped pagination, get by id, idempotent import)                        | done   |
| B3   | JPA adapter (`video` table) and store adapter `JsonVideoMetadataSource`                  | done   |
| B4   | `AppStartupRunner` import (also in `prod`), `GET /api/videos?page=&size=`, `GET /api/videos/{id}`, 404 JSON | done |
| B5   | Backend tests (67 tests, JaCoCo thresholds met)                                          | done   |
| F1   | `videosApi.ts`, `useVideos` (pages of 12, load more, retry); home with skeleton, error and "Load more" | done |
| F2   | `WatchPage` loads the video by id from the API, not-found and error states               | done   |
| F3   | Frontend tests (`testUtils/mockApi` answers by URL; 81 tests)                            | done   |
| F4   | `Sidebar` fix: every item is a real link with the active state of the current page; Upload (`/upload`) and My videos (`/my-videos`) show a `ComingSoonPage`, History goes to the existing `/profile/history` placeholder | done |
| C1   | Check on the full app: home with the grabber videos and opening one (E2E `videos.spec.ts`, #21); `prod` restart without duplicates (NFR-03 check on `docker compose`) | done |
| C2   | Prompt approved, PR reviewed, squash merge                                               | done (#8) |

Known limits, left for later stories:
* ~~Search filters only the pages already loaded~~: done on the backend in US-08 (Epic 5).
* `WatchPage` shows title and channel; description, category and tags arrived with US-06/07.
* Profile lists use a fixed sample of 5 videos stored in `localStorage` (US-03).

## Epic 2 — User profile (US-03) · merged to `main` (#13)

Prompt: [`prompts/12-user-profile.md`](../prompts/12-user-profile.md). Decision: D24 in
[`decisions.md`](decisions.md). Built on the base profile page of #6.

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain: description in `User` (up to 500 characters, trimmed, empty = none), `Avatar` (PNG, JPEG or WebP detected from the bytes, up to 2 MB), `UserProfile` with the video count | done |
| B2   | Ports `GetUserProfileUseCase`, `EditProfileUseCase`, `ListUserVideosUseCase`; `ProfileService` | done |
| B3   | `app_user.description`, `user_avatar` table (one row per user, `bytea` in PostgreSQL)    | done   |
| B4   | Public `GET /api/users/{id}` (no email), `/{id}/avatar` (cached, `?v=` version, `nosniff`), `/{id}/videos`; with session `PUT /api/users/me`, `PUT` / `DELETE /api/users/me/avatar` | done |
| B5   | Backend tests (JaCoCo met)                                                               | done   |
| F1   | `profileApi.ts`, `useUserProfile`                                                        | done   |
| F2   | `/profile`: avatar, description, video count and "Edit profile" (`ProfileEditor`); public `/users/:userId` without edit controls; video and comment authors link to it | done |
| F3   | Frontend tests (coverage thresholds met)                                                 | done   |
| C1   | Prompt approved, PR reviewed, squash merge                                               | done (#13) |

Known limits:
* The username can't be changed (videos and comments store the author's name).
* The profile lists still live in `localStorage` (see Epic 3).

## Epic 4 — Video upload and management (US-06, US-07) · merged to `main` (#9)

Prompt: [`prompts/10-video-upload-management.md`](../prompts/10-video-upload-management.md). Decision: D22 in
[`decisions.md`](decisions.md). Ported from the `US_division` branch onto the catalog model of `main` (D21).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain: `Video` with owner, tags and category; `VideoMetadata` rules; `InvalidVideoException`, `VideoAccessDeniedException`, `VideoStorageException` | done |
| B2   | Ports `UploadVideoUseCase`, `EditVideoUseCase`, `DeleteVideoUseCase`, `ListMyVideosUseCase`, `VideoFileStore`; `VideoService` (MP4 checks, file removed if the insert fails, owner-only edit/delete) | done |
| B3   | `video` table: `owner_id`, `category`, `video_tag`; `FileSystemVideoFileStore` (`.part` file renamed when complete) | done |
| B4   | `POST /api/videos` (multipart), `PUT` / `DELETE /api/videos/{id}`, `GET /api/videos/mine` (session); 400/403/413/500 JSON | done |
| B5   | Backend tests, including HTTP tests with the real security chain and a temporary store (115 tests, JaCoCo met) | done |
| F1   | `videosApi.ts`: `uploadVideo`, `updateVideo`, `deleteVideo`, `fetchMyVideoPage`, `VideoApiError` | done |
| F2   | `UploadPage` (`/upload`) and `MyVideosPage` (`/my-videos`: edit inline, delete with confirmation); visitors go to `/login` | done |
| F3   | `WatchPage` shows description, category and tags, "Edit video" link for the owner; no comments error for uploads without `.json` | done |
| F4   | Frontend tests (99 tests, coverage thresholds met)                                       | done   |
| C1   | Manual API check on a running backend (Tomcat): 37 MB upload, `/media` playback with range requests, owner edit, 403 for another user, fake MP4 400, 105 MB file 413, delete removes the file | done |
| C2   | Upload form, My videos and visitor redirect checked in the browser by the E2E suite (`videos.spec.ts`, #21) | done |
| C3   | Prompt approved, PR reviewed, squash merge                                               | done (#9) |

Known limits:
* Uploads have no thumbnail, duration or resolution (no ffmpeg in the backend yet).
* A new upload appears at the end of the catalog, which is ordered by `id` (D21); to discuss with the team.
* Deleting a video will also have to delete its playlist entries when that branch is merged (comments: done, D23).
* After a login triggered by `/upload`, the user lands on `/`, not back on `/upload`.

## Epic 5 — Search (US-08) · merged to `main` (#14)

Prompt: [`prompts/13-video-search.md`](../prompts/13-video-search.md). Decision: D26 in [`decisions.md`](decisions.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain `SearchQuery` (normalize, max 8 words / 100 characters, blank = no search)        | done   |
| B2   | `SearchVideosUseCase`, `VideoService.searchVideos` (blank query = catalog), `VideoRepository.search` | done |
| B3   | `VideoSearchQuery`: JPQL, every word must match, weighted score, ties by views then id, LIKE wildcards escaped | done |
| B4   | `GET /api/videos?q=&page=&size=` (public)                                                | done   |
| B5   | Backend tests: ranking, pagination, wildcards, odd input over HTTP (JaCoCo met)        | done   |
| F1   | Home asks the backend (`fetchVideoPage` with `q`, 300 ms debounce), empty-state message, search from any page goes to `/` | done |
| F2   | Frontend tests (coverage thresholds met)                                                 | done   |
| C1   | Manual check on a copy of the PostgreSQL data (61 videos): "music" 49, "official video" 36 with the phrase first, "%" literal, no match 0, blank = 61 | done |
| C2   | Search pages checked in the browser by the E2E suite (`search.spec.ts`, #21): results, empty state, search from another page | done |
| C3   | Prompt approved, PR reviewed, squash merge                                               | done (#14) |

Known limits:
* Substring search: no typo tolerance or plurals ("song" finds "songs", "songs" doesn't find "song"). See D26.
* The query is not in the URL yet, so a search can't be shared or kept on reload.

## Epic 6 — Comments (US-09) · merged to `main` (#12)

Prompt: [`prompts/11-video-comments.md`](../prompts/11-video-comments.md). Decision: D23 in
[`decisions.md`](decisions.md). Idea taken from the `US_division` branch, adapted to the model of `main` (D21, D22).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain `Comment`, `InvalidCommentException`; ports `ListCommentsUseCase`, `AddCommentUseCase`, `ImportCommentsUseCase`, `CommentRepository`, `CommentSource`; `CommentService` | done |
| B2   | `video_comment` table (deleted with its video), `JsonCommentSource`, import on startup after the videos | done |
| B3   | `GET` (public) and `POST` (session) `/api/videos/{id}/comments`; 400/401/404             | done   |
| B4   | Backend tests (160 tests, JaCoCo met)                                                    | done   |
| F1   | `videosApi.ts`: `fetchComments`, `addComment`; `useComments`                             | done   |
| F2   | `CommentsSection` in `WatchPage`: list, form, errors, sign-in prompt                     | done   |
| F3   | Frontend tests (109 tests, coverage thresholds met)                                      | done   |
| C1   | Check in the browser on `docker compose` (PostgreSQL): visitor prompt, comment after registering and after logging in, expired session, comments kept after a backend restart | done |
| C2   | Prompt approved, PR reviewed, squash merge                                               | done (#12) |

Known limits:
* Comments have no date in the UI and the list is not paginated.
* After a login from the comment prompt, the user lands on `/`, not back on the video (same as `/upload`).

## Epic 6 — Replies and likes (US-10) · merged to `main` (#17)

Prompt: [`prompts/12-comment-replies-likes.md`](../prompts/12-comment-replies-likes.md). Decision: D25 in
[`decisions.md`](decisions.md). Built on the US-09 comments (D23).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain: `Comment` with `parentId` and `Comment.reply` (one level), `CommentThread`, `LikeState`, `CommentNotFoundException` | done |
| B2   | Ports `ReplyToCommentUseCase`, `LikeCommentUseCase`, `CommentLikeRepository`; `ListCommentsUseCase` knows the viewer; `CommentService` builds the threads | done |
| B3   | `video_comment.parent_id` (replies deleted with their comment), `comment_like` table (pair as primary key, deleted with its comment or user) | done |
| B4   | `POST /api/comments/{id}/replies`, `PUT` / `DELETE /api/comments/{id}/like` (session); `GET` comments returns likes, `likedByMe` and replies; 400/401/404 | done |
| B5   | Backend tests (188 tests, JaCoCo met), including `video_id` staying `NOT NULL`             | done   |
| F1   | `videosApi.ts`: `replyToComment`, `setCommentLike`; `useComments` `reply` and `like`      | done   |
| F2   | `CommentsSection`: Like and Reply buttons for signed-in users, count only for visitors, replies behind a toggle, `@author ` prefill when replying to a reply | done |
| F3   | Frontend tests (119 tests, coverage thresholds met)                                      | done   |
| C1   | API check on `docker compose` with a fresh PostgreSQL database: two users and a visitor, idempotent likes, 401/404/400, replies and likes kept after a restart | done |
| C2   | Manual check of the UI in the browser on `docker compose` (Like, Reply, replies toggle, visitor view) | done |
| C3   | Prompt approved, PR reviewed, squash merge                                               | done (#17) |

Known limits:
* Upgrading an existing US-09 PostgreSQL database was not tested (`ddl-auto=update` adds `parent_id` and
  `comment_like`).
* Comments and replies can't be edited or deleted, and the list is still not paginated.

## Epic 7 — Analytics (US-11) · merged to `main` (#18)

Prompt: [`prompts/14-video-analytics.md`](../prompts/14-video-analytics.md). Decision: D27 in
[`decisions.md`](decisions.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain `VideoStats`, `ChannelAnalytics` (most viewed first, totals, empty without uploads) | done |
| B2   | Ports `GetMyAnalyticsUseCase`, `RecordViewUseCase`; `VideoRepository.findAllByOwner` / `incrementViewCount`, `countByVideoIds` in the comment and comment-like repositories; `AnalyticsService`, `VideoService.recordView` | done |
| B3   | `POST /api/videos/{id}/views` (public, 204/404), `GET /api/analytics` (session, 401)     | done   |
| B4   | Backend tests (JaCoCo met; 257 tests after merging US-08)                                | done   |
| F1   | `analyticsApi.ts` (`fetchAnalytics`, `recordView`); `WatchPage` counts a view when a video loads | done |
| F2   | `AnalyticsPage` at `/analytics` (totals, table, empty state, errors), sidebar link       | done   |
| F3   | Frontend tests (coverage thresholds met; 152 tests after merging US-08)                  | done   |
| C1   | Manual check on a copy of the PostgreSQL data: 401 without session, empty for a new user, 20 concurrent views add exactly 20, 404/400 for unknown/invalid ids, comment + reply + 2 likes counted, other users don't see them | done |
| C2   | Manual check of the page in the browser                                                  | done   |
| C3   | Prompt approved, PR reviewed, squash merge                                               | done (#18) |
| D1   | Redesign (branch `feature/analytics-design`): the Bootstrap table becomes a list with thumbnails (`fileKey` in the response), rank, views bar and metric pills; `/analytics` added to the SPA routes so a reload no longer gives 404 | done |

Known limits:
* Views are not deduplicated: a reload counts again (D27).
* No history over time (views per day, etc.): only the current totals.

## Improvement — Watch history · merged to `main` (#22)

Prompt: [`prompts/16-watch-history.md`](../prompts/16-watch-history.md). Decision: D28 in
[`decisions.md`](decisions.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Domain `WatchedVideo`; ports `RecordWatchUseCase`, `ListWatchHistoryUseCase`, `RemoveFromWatchHistoryUseCase`, `ClearWatchHistoryUseCase`, `WatchHistoryRepository`; `WatchHistoryService` | done |
| B2   | `watch_history` table (user + video as primary key, deleted with either), `WatchHistoryPersistenceAdapter` | done |
| B3   | `GET` / `DELETE /api/history`, `PUT` / `DELETE /api/history/{videoId}` (session); `/history` added to the SPA routes | done |
| B4   | Backend tests (283 tests, JaCoCo met: 99.2% instructions)                                 | done   |
| F1   | `historyApi.ts`; `WatchPage` records the video for signed-in users                        | done   |
| F2   | `HistoryPage` at `/history`: grouped by day, remove one, clear all with confirmation, load more, empty and error states, mobile layout | done |
| F3   | Profile: "Downloaded videos", "Account" and "Help and support" removed; "Playback history" and the sidebar go to `/history`; `/profile/history` redirects | done |
| F4   | Frontend tests (175 tests, coverage thresholds met)                                      | done   |
| C1   | Browser check (dev backend + Vite): light, dark, mobile, remove, clear, empty state, profile, redirect | done |
| C2   | Prompt approved, PR reviewed, squash merge                                               | done (#22) |

Also in this branch: the active sidebar item uses dark text on the yellow accent in both themes (in dark mode its
light text could not be read).

Known limits:
* Not in the E2E suite yet.

## Improvement — Video likes · branch `feature/video-likes` · PR #23, waiting for review

Prompt: [`prompts/17-video-likes.md`](../prompts/17-video-likes.md). Decision: D29 in [`decisions.md`](decisions.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | Ports `LikeVideoUseCase`, `VideoLikeRepository`; `VideoLikeService` (imported + ProTube likes, idempotent like/unlike) | done |
| B2   | `video_like` table (video + user as primary key, deleted with either), `VideoLikePersistenceAdapter` | done |
| B3   | `VideoLikesController`: public `GET`, with session `PUT` / `DELETE /api/videos/{id}/like`  | done   |
| B4   | Analytics: `likes` per video and in the totals (`VideoStats`, `ChannelAnalytics`, `AnalyticsResponse`) | done |
| B5   | Backend tests (295 tests, JaCoCo met: 99.3% instructions)                                 | done   |
| F1   | `fetchVideoLikes` / `setVideoLike`; `VideoLikeButton` in `WatchPage` (visitors: link to login); shared `ThumbIcon` | done |
| F2   | `AnalyticsPage`: "Likes" card and column                                                 | done   |
| F3   | Profile: "Favourites" shortcut, "Configuration" tab and the "available soon" placeholder removed (team decision: those pages won't be built); unknown `/profile/...` goes to `/profile` | done |
| F4   | Frontend tests (181 tests, coverage thresholds met), lint, build                         | done   |
| C1   | Browser check (light, dark, mobile)                                                       | done    |
| C2   | Prompt approved, PR reviewed, squash merge                                               | in review (#23) |

Known limits:
* Not in the E2E suite. No dislikes, no "liked videos" list, no likes on the catalog cards.

## Improvement — API documentation (Swagger + JSDoc) · branch `feature/api-docs`

Prompt: [`prompts/18-api-docs.md`](../prompts/18-api-docs.md). Decision: D30 in [`decisions.md`](decisions.md).
Overview: [`api.md`](api.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| B1   | `springdoc-openapi-starter-webmvc-ui` 2.6.0; `/v3/api-docs` and `/swagger-ui.html`, only `/api/**`, generic error responses off | done |
| B2   | `OpenApiConfig`: title, description (sessions, errors, `/media`), `JSESSIONID` cookie scheme, logout path | done |
| B3   | Controllers: `@Tag`, `@Operation`, `@ApiResponse` per status, `@SecurityRequirement` on session endpoints, `@Parameter` on query and form fields; `IndexController` and `TestController` hidden | done |
| B4   | `ApiDocsTest` (document, paths, security, Swagger UI with the `prod` static path); 286 tests, JaCoCo met | done |
| F1   | JSDoc on the API clients, `useAuth`, `useProfileLists`, `profileStats`, `videoMetadataForm`, `Env.ts`; 175 tests, lint, build | done |
| D1   | `docs/api.md`, D30, `architecture.md`, `DEVELOPMENT.md`, `AGENTS.md` rules for new endpoints | done |
| C1   | Swagger UI checked on `docker compose` (port 8080): register, then a protected call | pending |
| C2   | Prompt approved, PR reviewed, squash merge                                               | pending |

Known limits:
* Error bodies have no schema in the document (they are `Map`s); their shape is in the description and `api.md`.
* When `feature/video-likes` is merged, its `VideoLikesController` needs the same annotations and a line in `api.md`.
* No HTML generated from the JSDoc (TypeDoc not added).

## Other epics

Done on `main`: base profile page (#6, frontend only), PostgreSQL setup for `prod` (#5). The profile API arrived
with US-03 (#13, Epic 2 above).

Full `docker compose` delivery (NFR-03): done, see Epic 1 follow-ups. E2E tests (NFR-02): see below.

## E2E tests (NFR-02) · merged to `main` (#21)

Prompt: [`prompts/15-e2e-tests.md`](../prompts/15-e2e-tests.md). How to run it: [`e2e/README.md`](../e2e/README.md).

| Step | Task                                                                                     | Status |
|------|------------------------------------------------------------------------------------------|--------|
| E1   | `e2e/` Playwright package (Chromium), base URL from `E2E_BASE_URL`, one new user per test | done   |
| E2   | Specs: auth (US-01/02), catalog, playback and upload (US-04/05/06), search (US-08), comments, replies and likes (US-09/10); 12 tests | done |
| E3   | Local run against backend `dev` + Vite: 12 passed, and 36/36 with `--repeat-each=3`; the upload test removes its files | done |
| E4   | CI job `e2e`: `docker compose up --build`, wait for `/api/videos`, run the suite, app logs and report on failure | done |
| E5   | Green run of the `e2e` job in CI (PostgreSQL, SPA inside the jar)                         | done (#21) |
| E6   | Prompt approved, PR reviewed, squash merge                                               | done (#21) |

Known limits:
* Analytics (US-11) and the profile (US-03) are not in the suite yet; Chromium only.
* Playback is checked through the served file (range request, MP4 signature), not by playing it: Playwright's
  Chromium has no H.264 decoder.

## Refactor — hexagonal architecture · merged to `main` (#4)

Backend moved to ports and adapters (`decisions.md` D20, layout in `architecture.md`). No API or behaviour change:
same endpoints, status codes and JSON. Done: domain/application/infrastructure packages, ports, JPA and BCrypt
adapters, tests moved and adapted (47 tests, JaCoCo thresholds met), docs updated. Squash-merged in #4.
