# Architecture

How the parts of ProTube fit together. Rules and commands are in [`AGENTS.md`](../AGENTS.md); the reasons behind the
choices are in [`decisions.md`](decisions.md).

## Overview

```
Browser ──► React SPA (Vite dev server :5173, or bundled into the backend jar in prod)
              │  fetch / axios to ${VITE_API_DOMAIN}/api and ${VITE_MEDIA_DOMAIN}/media  (src/utils/Env.ts)
              ▼
            Spring Boot (:8080)
              ├── /api/**    web adapter → input port → service → output port → JPA adapter → H2 (dev) / PostgreSQL (prod)
              └── /media/**  static files from the video store folder (pro_tube.store.dir = ENV_PROTUBE_STORE_DIR)
                                ▲
            tooling/videoGrabber writes .mp4 / .webp / .json triples into the store folder
            (on startup the backend imports each .json into the `video` table, D21, and its comments, D23)
            uploads (US-06) are written there too, as upload-<uuid>.mp4 (D22)
```

## Backend (`backend/`, package `com.tecnocampus.LS2.protube_back`)

Hexagonal architecture (ports and adapters), see `decisions.md` D20:

```
        infrastructure/web ──► application/port/in ◄── application/service ──► application/port/out ◄── infrastructure/persistence
        (driving adapter)       (use cases)               (implements in,         (UserRepository,          (JPA adapter)
                                                           uses out)               PasswordHasher)   ◄── infrastructure/security
                                         all of them use domain/ (User, exceptions) — domain depends on nothing
```

| Hexagon part        | Package                        | Contents today                                                         |
|---------------------|--------------------------------|------------------------------------------------------------------------|
| Domain              | `domain/model`, `domain/exception` | `User` (plain Java, immutable, `normalizeEmail`), `Video` (record: owner, tags and category too; `isOwnedBy`, `withMetadata`), `VideoMetadata` (normalizes and validates what an owner can edit), `PageResult<T>`, `Comment` (trims and validates the text; `reply` keeps replies one level deep), `CommentThread` (a comment with its likes, `likedByMe` and replies), `LikeState`, `InvalidCommentException`, `CommentNotFoundException`, `UserAlreadyExistsException`, `UserNotFoundException`, `VideoNotFoundException`, `InvalidVideoException`, `VideoAccessDeniedException`, `VideoStorageException`; `User` also has the profile `description` (`withDescription`), `Avatar` (record: type detected from the bytes, PNG/JPEG/WebP up to 2 MB), `InvalidProfileException`, `ProfileNotFoundException`; `SearchQuery` (US-08: normalized search words, never fails); `VideoStats`, `ChannelAnalytics` (US-11: one row per video, most viewed first, and the totals; video likes since D29) |
| Input ports         | `application/port/in`          | `RegisterUserUseCase`, `FindUserUseCase`, `ListVideosUseCase`, `GetVideoUseCase`, `ImportVideosUseCase`, `UploadVideoUseCase`, `EditVideoUseCase`, `DeleteVideoUseCase`, `ListMyVideosUseCase`, `ListCommentsUseCase`, `AddCommentUseCase`, `ReplyToCommentUseCase`, `LikeCommentUseCase`, `ImportCommentsUseCase`, `GetUserProfileUseCase`, `EditProfileUseCase`, `ListUserVideosUseCase` (US-03, returning `UserProfile`), `SearchVideosUseCase`, `GetMyAnalyticsUseCase`, `RecordViewUseCase`, `LikeVideoUseCase` (D29) |
| Output ports        | `application/port/out`         | `UserRepository`, `PasswordHasher`, `VideoRepository`, `VideoMetadataSource`, `VideoFileStore`, `CommentRepository`, `CommentLikeRepository`, `CommentSource`, `AvatarRepository`, `VideoLikeRepository` (D29) |
| Use cases           | `application/service`          | `AuthService` (register, `getByEmail`), `VideoService` (paginated list with clamped page/size, get by id, idempotent import from the store; upload with MP4 checks, owner-only edit and delete, the owner's videos), `CommentService` (list as threads with likes for the viewer, add, reply, idempotent like/unlike, idempotent import of the store comments); `ProfileService` (public profile with avatar date and video count, the user's videos, edit own description and avatar); `VideoService.searchVideos` (blank query = catalog); `AnalyticsService` (the owner's videos with their like, comment and comment-like counts); `VideoService.recordView`; `VideoLikeService` (D29: imported + ProTube likes, idempotent like/unlike) |
| Web adapter         | `infrastructure/web`           | `AuthController` (`/api/auth/register`, `/login`, `/me`), `ApiExceptionHandler` (400/401/404/409 JSON), DTOs in `dto/`, `VideosController` (`GET /api/videos?page=&size=` → `VideoPageResponse`, `GET /api/videos/{id}` → `VideoDetailResponse` or 404, `GET /mine`, multipart `POST`, `PUT /{id}`, `DELETE /{id}`; 400/403/413/500 JSON from `ApiExceptionHandler`), `CommentsController` (`GET` public and `POST` with session at `/api/videos/{id}/comments`; with session `POST /api/comments/{id}/replies`, `PUT` / `DELETE /api/comments/{id}/like` → `LikeResponse`), `TestController` (`/api/hello`), `IndexController` (Thymeleaf leftovers); `UsersController` (public `GET /api/users/{id}`, `/{id}/avatar`, `/{id}/videos`; `PUT /api/users/me`, `PUT`/`DELETE /api/users/me/avatar` with session); `GET /api/videos?q=` searches (US-08); `POST /api/videos/{id}/views` (public, 204/404); `AnalyticsController` (`GET /api/analytics` with session → `AnalyticsResponse`); `WatchHistoryController` (with session: `GET /api/history?page=&size=` → `WatchHistoryPageResponse`, `PUT /api/history/{videoId}` 204/404, `DELETE /api/history/{videoId}`, `DELETE /api/history`); `VideoLikesController` (D29: public `GET`, with session `PUT` / `DELETE /api/videos/{id}/like` → `LikeResponse`) |
| Persistence adapter | `infrastructure/persistence`   | `UserJpaEntity` → table `app_user` (`id`, unique `email`, unique `username`, `password_hash`), `UserJpaRepository` (Spring Data, package-private), `UserPersistenceAdapter`; `VideoJpaEntity` → table `video` (`id`, unique `file_key`, metadata), `VideoJpaRepository`, `VideoPersistenceAdapter` (catalog pages ordered by `id`, an owner's pages newest first); `owner_id`, `category` and the `video_tag` table; `CommentJpaEntity` → table `video_comment` (deleted with its video by the database; `parent_id` for replies, deleted with their comment), `CommentJpaRepository`, `CommentPersistenceAdapter`; `CommentLikeJpaEntity` → table `comment_like` (primary key `comment_id` + `user_id`, deleted with its comment or user), `CommentLikeJpaRepository`, `CommentLikePersistenceAdapter`; `app_user.description`; `AvatarJpaEntity` → table `user_avatar` (`user_id`, `content_type`, `content` as `bytea`, `updated_at`), `AvatarPersistenceAdapter`; `VideoSearchQuery` (JPQL search with a relevance score, used by `VideoPersistenceAdapter.search`); analytics (US-11): `viewCount` incremented with one `UPDATE`, comments and comment likes counted per video with grouped queries; `WatchHistoryJpaEntity` → table `watch_history` (primary key `user_id` + `video_id`, `watched_at`, deleted with its user or video), `WatchHistoryJpaRepository`, `WatchHistoryPersistenceAdapter`; `VideoLikeJpaEntity` → table `video_like` (D29: primary key `video_id` + `user_id`, `liked_at`, deleted with its video or user), `VideoLikeJpaRepository`, `VideoLikePersistenceAdapter` |
| Security adapters   | `infrastructure/security`      | `BCryptPasswordHasher`, `AppUserDetailsService` (Spring Security user loading via `FindUserUseCase`) |
| Store adapter       | `infrastructure/store`         | `JsonVideoMetadataSource`: reads the videoGrabber `{fileKey}.json` files of `pro_tube.store.dir`, skips invalid ones and those without `.mp4`; `FileSystemVideoFileStore`: writes uploads as `{fileKey}.mp4` (temporary `.part` file renamed at the end) and deletes a video's files; `JsonCommentSource`: reads the comments of the `{fileKey}.json` files |
| Configuration       | `infrastructure/config`        | `MvcConfig` (`/media/**`, CORS), `SecurityConfig` (filter chain: public routes, 401, logout; BCrypt `PasswordEncoder`; `AuthenticationManager`), `OpenApiConfig` (API title, `JSESSIONID` cookie scheme, logout path for the docs) |

API documentation: springdoc reads the controllers and their OpenAPI annotations (`@Tag`, `@Operation`,
`@ApiResponse`, `@SecurityRequirement`) and serves the OpenAPI 3 document at `/v3/api-docs` and Swagger UI at
`/swagger-ui.html` (public, all profiles). Only `/api/**` is documented. Overview and endpoint list in
[`api.md`](api.md) (D30). The annotations live only in `infrastructure/web`, so `domain` and `application` stay free
of them.

Rules: dependencies only point inwards (`infrastructure` → `application` → `domain`); `domain` has no framework
imports; controllers depend on input ports, services on output ports; HTTP bodies are DTO records in
`infrastructure/web/dto/`, never domain objects or JPA entities.

Profiles: `dev` (default) uses in-memory H2 with `ddl-auto=update` and the console at `/h2-console`
(`jdbc:h2:mem:mydb`, user `sa`). `prod` points to PostgreSQL 16 (`compose.yaml`, service `db`) through `ENV_PROTUBE_DB_*`
variables; the global `ddl-auto=update` creates/updates the schema there too (no migrations yet).

Startup: `AppStartupRunner` calls `ImportVideosUseCase` and then `ImportCommentsUseCase` when `pro_tube.load_initial_data=true` (both profiles). A video has a database `id` (used in `/watch/{id}` and the API) and a `fileKey` (its file names under `/media`).

## Frontend (`frontend/`)

* `main.tsx` wraps `App` in a `BrowserRouter`; `App.tsx` composes `Navbar` + `Sidebar` and routes the main area:
  `/` videos, `/watch/:videoId` `WatchPage`, `/login` `LoginPage`, `/register` `RegisterPage`, `/profile/*` `ProfilePage`,
  `/upload` `UploadPage`, `/my-videos` `MyVideosPage`, `/analytics` `AnalyticsPage`, `/history` `HistoryPage`.
* Catalog (US-04): `videosApi.ts` (`fetchVideoPage`, `fetchVideo`, DTO types) and `useVideos` (pages of 12, `loadMore`,
  `retry`). The home shows a skeleton, then the grid and a "Load more" button; `WatchPage` loads `GET /api/videos/{id}`
  and builds the `/media/{fileKey}.mp4|.webp` URLs from the `fileKey`.
* Search (US-08): the navbar query reaches the home page, which waits until the user stops typing
  (`useDebouncedValue`, 300 ms) and asks `GET /api/videos?q=` through `useVideos` with a search fetcher. Submitting the
  search box from another page goes to `/`. No matches shows an empty-state message.
* Analytics (US-11): `AnalyticsPage` (sidebar "Analytics", visitors go to `/login`) calls `fetchAnalytics` of
  `analyticsApi.ts` and shows the totals and a list of the user's videos (thumbnail from `fileKey`, rank, views bar
  relative to the most viewed one, metrics), or an empty state with a link to `/upload`.
  `WatchPage` calls `recordView` (`POST /api/videos/{id}/views`) once each time a video loads; a failure is ignored.
* Watch history (D28): `WatchPage` also calls `recordWatch` (`PUT /api/history/{id}`) of `historyApi.ts` when a
  signed-in user opens a video. `HistoryPage` (sidebar "History" and the profile shortcut; `/profile/history` redirects
  to it; visitors go to `/login`) lists the videos last watched first, grouped by day, with "Load more", a remove
  button per video and "Clear all history" with an inline confirmation. `VideoThumbnail` is shared with
  `AnalyticsPage`.
* Comments (US-09, US-10): `CommentsSection`, inside `WatchPage`, lists them and has the form (or a link to `/login`
  for visitors); `useComments` calls `fetchComments` / `addComment` / `replyToComment` / `setCommentLike` of
  `videosApi.ts`. Signed-in users get Like and Reply buttons, visitors only see the like count; replies are behind a
  toggle under their top-level comment. Likes and replies are shown from the backend's answer (not optimistic); if
  saving fails, the error is shown and the text is kept.
* Video likes (D29): `VideoLikeButton`, in `WatchPage` next to the channel, calls `fetchVideoLikes` / `setVideoLike`
  of `videosApi.ts`. Signed-in users like and unlike (count from the backend's answer); visitors see the count as a
  link to `/login`; if the likes can't be loaded the button is hidden. `ThumbIcon` is shared with `CommentsSection`.
  `AnalyticsPage` shows the video likes as their own metric.
* Profiles (US-03): `profileApi.ts` (`fetchProfile`, `fetchUserVideoPage`, `updateProfile`, `uploadAvatar`,
  `removeAvatar`, `avatarUrl`) and `useUserProfile`. `/profile` shows the signed-in user's avatar, description and
  video count, with an "Edit profile" form (`ProfileEditor`), the tabs "My profile" and "Lists" and the "Playback
  history" shortcut (any other `/profile/...` address goes back to `/profile`); `/users/:userId` is the read-only public profile with the
  user's videos (`useVideos` with a profile fetcher). Video and comment authors link to it.
* Upload and management (US-06, US-07): `videosApi.ts` also has `uploadVideo` (multipart), `updateVideo`, `deleteVideo`
  and `fetchMyVideoPage`, all with `credentials: 'include'`, throwing `VideoApiError` with the backend message.
  `UploadPage` and `MyVideosPage` send visitors to `/login`; both use `VideoMetadataFields` (title, description,
  tags, category) and the validation in `videoMetadataForm.ts`. `WatchPage` shows description, category and tags,
  and an "Edit video" link (`/my-videos?edit={id}`) to the owner.
* Hooks (`src/use*.ts`) call the API; components are presentational and receive data as props.
* `useAuth` (`src/useAuth.tsx`) holds the signed-in user in a context provided by `AuthProvider` in `main.tsx`;
  it throws `AuthError` (`status`, `message`, `fieldErrors`) when the API answers 400 / 401 / 409 or is unreachable.
* "Sign in" in `Navbar` links to `/login`; `RegisterPage` and `LoginPage` hold the forms
  (F3, F4). `App` reads `useAuth` and passes the user and sign out to `Navbar`, which shows the username and
  "Sign out" when signed in (F5).

## Authentication flow (Epic 1, merged in #2)

```
RegisterPage / LoginPage ──► useAuth (fetch, credentials: 'include')
   POST /api/auth/register  → validate DTO → AuthService.register (normalize email, check duplicates, BCrypt)
                              → start session → 201 UserResponse
   POST /api/auth/login     → AuthenticationManager → AppUserDetailsService → session cookie JSESSIONID → 200
   GET  /api/auth/me        → current user from the session, 401 without one
   POST /api/auth/logout    → Spring Security invalidates the session → 204
Errors (ApiExceptionHandler): 400 {message, errors{field: msg}} · 409 {message} · 401 {message}
```

US-09 and US-10 use the same session: writing comments, replying and liking need it (401 otherwise).
