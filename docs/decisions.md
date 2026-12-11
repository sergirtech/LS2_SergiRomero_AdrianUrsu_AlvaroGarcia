# Design decisions

Short records of decisions the team must be able to justify. Newest last. Status: **Accepted** (implemented or
agreed), **Proposed** (planned, not implemented yet), **Open** (needs a team decision).

## D1 — Email + password login instead of Google OAuth2 (Accepted)
US-01 literally asks for "an email and password". The Google OAuth2 properties in `application.properties` come from
the course template and are unused (no OAuth2 client dependency). They can be removed or kept for a later extension.

## D2 — Server session (`JSESSIONID`) instead of JWT (Accepted, step B5)
Native to Spring Security, real logout (the server invalidates the session) and expiry for free through
`server.servlet.session.timeout` (30 min default), which covers US-02 AC3. JWT would make logout and expiry harder
to do right for no MVP benefit.

## D3 — BCrypt password hashes (Accepted)
Slow by design and salted per password; the salt is stored inside the hash, so one `password_hash` column is enough.
The `PasswordEncoder` interface is injected so tests can mock it and the algorithm can change in one place.
Since B5 it comes from `spring-boot-starter-security` (B3 used `spring-security-crypto` alone).

## D4 — Normalize emails (trim + lowercase, `Locale.ROOT`) (Accepted)
Otherwise `Ana@x.com` and `ana@x.com` would be two accounts, breaking US-01 AC2. The same helper
(`User.normalizeEmail`, in the domain since D20) must be used at login. `Locale.ROOT` avoids locale-dependent lowercasing.

## D5 — Duplicate protection in two layers (Accepted)
`AuthService` checks `existsByEmail` / `existsByUsername` to return a clear message; the `UNIQUE` constraints on
`app_user` stop the race where two simultaneous registrations both pass the check.

## D6 — Table name `app_user` (Accepted)
`user` is a reserved word in H2 and PostgreSQL.

## D7 — `username` as the required profile field (Accepted, confirm with the team)
US-01 mentions "required profile fields" without listing them. Username is unique, 3–30 characters.

## D8 — Password policy 8–72 characters (Accepted, step B4)
8 is the usual minimum length; 72 because BCrypt ignores bytes beyond 72.

## D9 — DTO records instead of exposing entities (Accepted, step B4)
Input DTOs prevent mass assignment (`id`, `passwordHash`); `UserResponse` has no hash field, so it can't leak.

## D10 — Validation on both sides (Proposed, B4 + F3)
Client-side for immediate feedback; Bean Validation on the server is the source of truth (US-01 AC3).

## D11 — HTTP errors as JSON from one `@RestControllerAdvice` (Accepted, B4/B5)
400 invalid fields `{message, errors}`, 409 duplicate `{message}`, 401 bad credentials with a generic "Incorrect email
or password" so login doesn't reveal which emails exist (registration does, because US-01 AC2 requires it).

## D12 — 401 instead of redirect for unauthenticated API calls (Accepted, step B5)
Spring Security's default redirects to an HTML login form the SPA doesn't have.

## D13 — CSRF disabled for the MVP (Accepted, step B5, known risk)
With cookie sessions CSRF is a real risk. Options: disable it for the MVP and document the risk, or keep it with
`CookieCsrfTokenRepository` and send `X-XSRF-TOKEN` from the frontend. Decision: disabled for the MVP to keep the
frontend simple; documented as a known risk to revisit before production.

## D14 — CORS with credentials for dev (Accepted, step B7)
The session cookie only travels from `:5173` to `:8080` with `allowCredentials(true)` and an explicit origin pattern
(`http://localhost:[*]`), not `*`. In prod the SPA is served by the backend (same origin). The unused `/auth/**` mapping (OAuth leftover) was removed.

## D15 — Add `spring-boot-starter-security` together with the filter chain (Accepted)
Adding it alone protects every route with a generated password and breaks `GET /api/videos`; each commit must leave
the app working.

## D16 — `react-router` for `/login` and `/register` (Accepted, step F1)
Real URLs and back-button support; also needed later for the video detail page (US-05). Version 7: v8 requires
React ≥ 19.2.7 and Node ≥ 22.22 (the project uses React 19.1 and Node 22).

## D17 — `fetch` in `useAuth` (Accepted, step F2)
Frontend rules require mocking HTTP with `jest-fetch-mock`, and `credentials: 'include'` is explicit. `useAuth`
reads a React context (`AuthProvider` in `main.tsx`) so the pages and the `Navbar` share one signed-in user; on load
it calls `GET /api/auth/me` to restore the session after a reload.

## D18 — Registration starts a session (Accepted, step B6)
After a successful registration the user is already logged in, through the same `AuthenticationManager` as login,
so there is only one way to create a session. Cost: BCrypt runs twice on registration (~100 ms).

## D19 — New session id on login (Accepted, step B6)
The login is done in `AuthController`, not by `formLogin`, so the session fixation protection is applied by hand
with `request.changeSessionId()` before saving the `SecurityContext` in the session.

## D20 — Hexagonal architecture (ports and adapters) in the backend (Proposed, confirm with the team)
The business rules (`domain/`, `application/`) no longer depend on JPA, Spring Security or HTTP: the domain `User`
is a plain object, and the application talks to the outside only through ports (`UserRepository`,
`PasswordHasher`). Benefits: the move to PostgreSQL (NFR-01) or another store only touches
`infrastructure/persistence`; services are unit-tested with mocked ports and no Spring context; each new epic has an
obvious place for each class. Done early (only Epic 1 existed) because the cost grows with every feature.
Trade-offs accepted to keep it simple: `@Service` stays on the application services instead of wiring them in a
`@Configuration` class; ports live in `application/port` (not in `domain`); a JPA entity + mapper duplicates the
`User` fields. `UserNotFoundException` replaces Spring's `UsernameNotFoundException` in the application;
`AppUserDetailsService` translates it, and `ApiExceptionHandler` answers 401 for it, so the API behaves as before.

## D21 — Video catalog in the database, imported from the store on startup (Proposed, US-04)
The catalog is a `video` table, not a directory listing on every request, so pagination, search (US-08), owners and
metadata edits (US-06/07) and analytics (US-11) can query it. On startup `AppStartupRunner` reads every videoGrabber
`{fileKey}.json` in `pro_tube.store.dir` and inserts the ones whose `fileKey` is not stored yet; files without a
`.mp4`, without a title or with invalid JSON are skipped with a warning. The import is idempotent, so
`pro_tube.load_initial_data=true` in `prod` as well (otherwise the catalog would be empty there).
Each video has two keys: the database `id` (URLs `/watch/{id}`, `/api/videos/{id}`) and the `fileKey` (file names in
the store). Uploaded videos (US-06) will get their own `fileKey` without clashing with the grabber ids.
`GET /api/videos?page=&size=` (default 12, max 48, ordered by `id`) clamps out-of-range values instead of answering
400, so the list never errors. Tags and categories of the JSON are not imported; its comments are, since D23.
## D21 — Docker delivery: one `app` container + PostgreSQL, demo defaults in compose (Proposed, confirm with the team)
NFR-03 asks for `docker compose up` on a clean machine with no manual steps. The root `Dockerfile` builds the jar
with the Maven `prod` profile, which already builds the frontend and serves it from the jar (same origin: no CORS,
the `JSESSIONID` cookie just works), so compose has two services, `app` and `db`, instead of a separate nginx
frontend. `app` waits for the `db` healthcheck and mounts `tooling/videos/` as the video store. To avoid a manual
`.env` step, `compose.yaml` defaults the database, user and password to `protube`: a conscious exception to "no
credentials in committed files", acceptable because it is a local demo database; real values override the defaults
through environment variables or a git-ignored `.env`.

## D22 — Uploads go to the video store as files, owned by the uploader (Proposed, US-06 / US-07)
An uploaded MP4 is written to `pro_tube.store.dir` as `upload-<uuid>.mp4`, next to the videoGrabber files, and gets a
row in the same `video` table with `owner_id`, `tags` (table `video_tag`) and `category`. So the catalog, `/watch`
and `/media` treat both kinds of video the same way, and the database only holds metadata (the `US_division` branch
stored the bytes in the database instead; that does not scale to 100 MB files and was dropped).
* Upload: `POST /api/videos` (multipart: `file`, `title`, `description`, `tags`, `category`), session required. Only
  `.mp4` up to 100 MB whose bytes 4-7 are `ftyp`. The file is copied to a `.part` file and renamed when complete;
  if the database insert fails the file is deleted, so nothing half-uploaded is published (US-06 criterion 3).
* Imported videos have `owner_id = null`: nobody can edit or delete them.
* Edit (`PUT /api/videos/{id}`: title, description, tags, category) and delete (`DELETE`, removes the row and the
  files) are owner only: another user gets **403**, not 404, because US-07 asks for the action to be "denied".
* Rules live in the domain (`VideoMetadata`: title 1-150, description up to 10 000, up to 10 tags of 30 characters,
  lowercased without duplicates, category up to 50). The frontend repeats them only to answer faster.
* `GET /api/videos/mine` lists the user's videos newest first. The public catalog keeps D21's `id` order, so a new
  upload appears at the end of the catalog (to discuss with the team: newest first would move it to the top).
* Uploads have no thumbnail (`.webp`), duration or resolution: the card falls back to its placeholder. Generating
  them needs ffmpeg in the backend, left for later.

## D23 — Comments in their own table, videoGrabber comments imported on startup (Proposed, US-09)
Comments live in `video_comment` (`video_id`, `author_id`, `author_name`, `text`, `created_at`).
`GET /api/videos/{id}/comments` is public and lists them newest first; `POST` needs a session (401 otherwise), so a
visitor sees "Sign in to add a comment" instead of the form.
* Rules live in the domain (`Comment`): trimmed, 1-1000 characters, 400 otherwise. The frontend repeats the limit
  only to answer faster.
* The comments of the videoGrabber `.json` files are imported after the videos, so all comments come from one API.
  They have `author_id = null` because their authors are not ProTube users. A video that already has imported
  comments is skipped, so restarts don't duplicate them, and each video's import is all or nothing. Texts over 1000
  characters are cut without splitting an emoji.
* The foreign key to `video` is `ON DELETE CASCADE`: deleting a video deletes its comments in the database, with no
  change in `VideoService` and no possible orphans.
* `author_name` is stored with the comment, like the author of a video (imported comments have no user to join). If
  usernames become editable, old comments keep the old name.
* The list is not paginated: the video with most comments has 14 today.
* Replies and likes (US-10), and editing or deleting comments, are out of scope.

## D24 — Profile: description in `app_user`, avatar as an image in its own table (Proposed, US-03)
US-03 asks for an avatar, a description and a public profile without edit controls.
* The description is a column of `app_user` (up to 500 characters, trimmed, empty means none). The rule lives in the
  domain (`User.withDescription`); the frontend repeats it only to answer faster.
* The avatar is stored in the database, in `user_avatar` (one row per user, `bytea` in PostgreSQL), not in the video
  store like uploads (D22): it is small (2 MB at most) and is part of the user's data, so it survives restarts and
  backups with it. A separate table keeps the image out of every user query.
* Only PNG, JPEG and WebP, detected from the file's bytes, not from its name or the browser's Content-Type. SVG is
  refused because it can carry scripts. The image is served with `X-Content-Type-Options: nosniff`.
* `GET /api/users/{id}` is public and has no email; `GET /api/users/{id}/avatar` and `/{id}/videos` too. Editing goes
  through `PUT /api/users/me`, `PUT`/`DELETE /api/users/me/avatar`: the user is always the one of the session, so
  nobody can change someone else's profile (401 without a session).
* The profile returns `avatarVersion` (when the avatar changed) and the frontend asks for
  `/api/users/{id}/avatar?v={version}`: the browser can cache it for a day and a new avatar still shows at once.
* The username can't be changed yet: videos and comments store the author's name (D22, D23), so renaming would need
  to update them too.
* Editing or deleting comments is out of scope. Replies and likes (US-10) came later: see D24.

## D25 — Replies are comments with a parent, likes in their own table (Proposed, US-10)
A reply is a row of `video_comment` with `parent_id` set, so it has the same rules (1-1000 characters), the same
author fields and can be liked like any comment. Likes live in `comment_like`, whose primary key is the pair
(`comment_id`, `user_id`).
* Replies nest **one level**: `parent_id` always points to a top-level comment. Replying to a reply adds the new
  reply to the same top-level comment (`Comment.reply`), and the frontend starts the box with `@author ` so it is
  clear who is answered. Deeper trees would need recursive queries and get unreadable on a phone.
* Endpoints, all with a session (401 otherwise, 404 for an unknown comment): `POST /api/comments/{id}/replies`
  (201, the new reply), `PUT /api/comments/{id}/like` and `DELETE /api/comments/{id}/like` (both answer
  `{likeCount, liked}`). Like and unlike are idempotent, so a double click or a retry can't count twice: the primary
  key makes a second like impossible in the database itself.
* `GET /api/videos/{id}/comments` stays public and now returns the top-level comments (newest first), each with
  `likeCount`, `likedByMe` and its `replies` (oldest first, so a conversation reads top to bottom). `likedByMe` is
  always false for a visitor. The number of queries doesn't grow with the comments: one each for the comments, the
  like counts and the viewer's likes of the video.
* Visitors see the like counts but no Like or Reply buttons (they get the same "Sign in to add a comment" link).
* Deletes cascade in the database (`ON DELETE CASCADE`): deleting a video deletes its comments, a comment its
  replies, and a comment or a user their likes. `comment_like` also stores `liked_at`, kept for analytics (US-11).
* `video_id` is mapped twice in `CommentJpaEntity` (relation + read-only copy); both say `nullable = false`, because
  Hibernate builds the column from the copy and would otherwise create it nullable. `ddl-auto=update` never tightens
  an existing column, so a database created with the wrong schema has to be recreated. A test checks it stays
  `NOT NULL`.
* The like counts and the replies of the frontend are updated from the backend's answer, not optimistically: if the
  request fails, nothing changes and the error is shown next to the comment.

## D26 — Search in the database with a weighted LIKE score (Proposed, US-08)
US-08 asks for matches in title, description, etc., ranked by relevance, and lets the team choose the empty query.
* `GET /api/videos?q=` searches the whole catalog in the database (before, the browser only filtered the pages it had
  loaded). Without `q` it is the catalog as before.
* A video matches when **every word** of the query appears in its title, description, author, category or tags
  (case-insensitive, substring). The score adds 5 per word in the title, 3 in a tag, 2 in the category or author and
  1 in the description, plus 10 when the whole query is in the title and 20 when it is the exact title. Ties go to
  the most viewed video, then by id, so pages don't repeat or skip videos.
* Plain JPQL with `LIKE`, so it runs the same on H2 and PostgreSQL. PostgreSQL full-text search (`tsvector`) would
  rank better and handle plurals, but it doesn't run on H2 and needs language settings; with ~60 videos a full scan
  is fast enough. If the catalog grows, that is the next step.
* Empty query (team decision): it shows the whole catalog, never an error. The query is normalized in the domain
  (`SearchQuery`): lower case, duplicate words removed, at most 8 words and 100 characters (longer ones are cut, not
  rejected). `%`, `_` and `!` are searched literally.
* The frontend waits 300 ms after the last key before asking, and a new search starts again from page 1.

## D27 — Analytics computed on request, views counted by the watch page (Proposed, US-11)
US-11 asks for metrics "(e.g. views, comments, likes)" of the user's own videos, and an empty state without uploads.
* Metrics per video: **views**, **comments** (comments and replies) and **comment likes** (likes of those comments).
  There is no way to like a video in ProTube (the `likeCount` of a video only comes from the videoGrabber, and
  imported videos have no owner), so "likes" means the likes the video's comments got. (Video likes arrived later
  with D29 and were added as their own metric.) Shown as totals plus one row
  per video, most viewed first (newest first on a tie).
* Views were never counted before: every uploaded video stayed at 0. Now `WatchPage` sends
  `POST /api/videos/{id}/views` (public, 204, 404 for an unknown video) each time it loads a video, and the backend
  adds one with a single `UPDATE ... set view_count = view_count + 1`, so two views at the same time both count.
  No deduplication: reloading the page counts again, and anyone could inflate the counter with a script. Good enough
  for the MVP; per-user or per-session counting would need its own table.
* `GET /api/analytics` (session, 401 otherwise) computes everything when asked: the owner's videos, then one grouped
  query for the comments and one for the comment likes of all of them, so the number of queries doesn't grow with
  the videos. No stored statistics or history over time yet (`comment_like.liked_at` and `video_comment.created_at`
  would allow it later). Not paginated: a user's uploads are few.
* A user without uploads gets `200` with zero totals and an empty `videos` list, and the page shows an empty state
  with a link to upload, never an error.
* The frontend keeps the analytics calls in their own `analyticsApi.ts`, so it doesn't touch `videosApi.ts`, which
  US-03 and US-08 also changed.

## D28 — Watch history in the database, one entry per user and video (Proposed, improvement)
The sidebar "History" and the profile "Playback history" were placeholders. The history is an improvement beyond the
MVP; it is stored in the backend, not in `localStorage` like the profile lists, so it follows the user to any browser.
* Table `watch_history` with primary key (`user_id`, `video_id`) and `watched_at`. Watching a video again only updates
  `watched_at`, so the list never repeats a video and moves it to the top, like other video sites. Entries are deleted
  by the database with their user or video (`ON DELETE CASCADE`).
* Recorded by the watch page with its own call, `PUT /api/history/{videoId}` (session, 204, 404 for an unknown video),
  only for signed-in users. PUT because sending it twice gives the same result. The public
  `POST /api/videos/{id}/views` (D27) stays as it was, so visitors' views still count and the two features don't
  depend on each other.
* `GET /api/history?page=&size=` returns the entries last watched first (20 per page, at most 50), each with the video
  summary and `watchedAt`; the page groups them by day in the user's time zone. `DELETE /api/history/{videoId}`
  removes one video and `DELETE /api/history` clears everything; both answer 204 even if there was nothing to delete.
* The adapter first tries one `UPDATE` and only inserts when the video is new in the history; if two requests insert
  at the same time, the primary key rejects the second one and it updates instead.
* Not done: pausing the history, searching in it, or remembering where the video was left.

## D29 — Video likes on top of the imported ones, in their own table (Proposed, improvement)
The MVP only asks for comment likes (US-10). Liking a video is an improvement ("Rating videos" in `README.md`), and it
also gives the analytics (US-11) a real "likes" metric: before, D27 had to use the comment likes because there was no
way to like a video.
* Only likes, no dislikes: one button, like comment likes. Table `video_like` with primary key (`video_id`, `user_id`)
  and `liked_at`, deleted by the database with its video or user (`ON DELETE CASCADE`), so a user likes a video at most
  once, even with a double click.
* The count shown is the `likeCount` the video brought from the videoGrabber (0 for uploads) **plus** the ProTube
  likes, the same way views add up on top of the imported ones (D27). It is counted when asked, not stored in
  `video.like_count`, so it can't drift from the table.
* Endpoints at `/api/videos/{id}/like`, all answering `{likeCount, liked}` and 404 for an unknown video: `GET` is
  public (`liked` is false for visitors), `PUT` likes and `DELETE` unlikes with a session (401 otherwise). Both are
  idempotent, like the comment likes. `GET /api/videos/{id}` keeps returning only the imported `likeCount`: the watch
  page reads the likes from the new endpoint, which also knows the viewer.
* The watch page shows the button next to the channel. Visitors see the count as a link to the login page. The count
  changes only with the backend's answer (not optimistic), so a failed like is never shown.
* Analytics: each video row and the totals get **Likes** (imported + ProTube, with one grouped query for all the
  owner's videos), next to comments and comment likes.
* Not done: a "liked videos" list (the team decided not to build a favourites page), dislikes, likes in the catalog
  cards.


## D30 — API documentation generated from the code with springdoc-openapi (Proposed, improvement)
The README lists "Documentation (Swagger, JSDocs etc.)" as an improvement, and the API had grown to ~30 endpoints
documented only in `project-status.md` and the decisions.
* `springdoc-openapi-starter-webmvc-ui` **2.6.0** generates the OpenAPI 3 document from the controllers
  (`/v3/api-docs`, also `.yaml`) and serves Swagger UI (`/swagger-ui.html`). 2.6.x is the line for Spring Boot 3.3;
  2.7+ needs Spring Framework 6.2. Generated from the code, so it can't drift from the real endpoints like a
  hand-written file would.
* Public in every profile, also in Docker, so the team and the professor can try the API on port 8080. Nothing in it
  is secret: it only describes endpoints that are already public to the SPA. `SecurityConfig` needs no change: the
  docs paths are outside `/api/**`, which already falls under `anyRequest().permitAll()`.
* Only `/api/**` (`springdoc.paths-to-match`); `IndexController` (SPA routes) and `TestController` (`/api/hello`) are
  `@Hidden`. Logout is not a controller method (Spring Security filter), so `OpenApiConfig` adds it by hand.
* The session is described as an `apiKey` scheme in a cookie (`JSESSIONID`) and the protected endpoints reference it
  with `@SecurityRequirement`. Swagger UI can't set that cookie by hand (browsers forbid it), but calling login from
  the same page sets it, so the protected calls work after that.
* `springdoc.override-with-generic-response=false`: otherwise every `@ExceptionHandler` of `ApiExceptionHandler`
  (409, 413, 500...) would be listed on every endpoint. Each method lists its own `@ApiResponse`s instead.
* Error bodies are `Map`s, so they have no schema in the document; their shape is explained in the API description
  and in `docs/api.md`. A record only for the docs would be dead code that fails the JaCoCo per-class rule.
* Frontend: the API clients (`*Api.ts`), hooks and helpers have JSDoc (`@param`, `@returns`, `@throws`), so editors
  show it on hover. No HTML generated from it (TypeDoc), to avoid a new dependency.
* `ApiDocsTest` checks the document is served, has the main paths, marks the session endpoints and that Swagger UI
  loads with the `prod` static path pattern (`/media/**`).

