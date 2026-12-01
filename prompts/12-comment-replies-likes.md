# Comment replies and likes (US-10)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/comment-replies-likes`_
**Used for:** implementing US-10 (reply to and like comments) end to end on top of the US-09 comments (D23).

## Prompt

Initial prompt:

```
Read and understand the following files: AGENTS.md, REQUIREMENT.md, README.md, DEVELOPMENT.md that exists in the
project.

Then move on US-10, keep the logic as stated in REQUIREMENT.md but adding the following (if it not conflicts with the
already stated requirements or is already done):

Persist the likes and comments in PostreSQL's project database
Create the necessary buttons (Like and Reply) for a comment (a reply is also a comment), make them accessible by an
authenticated user, but not for unauthenticated users.

Stop and ask whether to continue with the development with every important step and decisions
```

Decisions given during the session (summarized):

```
- Replies nest one level only (stored as comments with a parent_id); replying to a reply adds it to the same
  top-level comment.
- Visitors see the like count only, without Like or Reply buttons.
- Keep H2 for dev and tests, PostgreSQL for prod and docker compose (same as US-09).
- Branch feature/comment-replies-likes from main; backend first (domain + persistence), stopping for review.
- Frontend: replies are shown behind a collapsed toggle; clicking Reply on a reply prefills the box with "@author ".
- Docker check on a fresh PostgreSQL database only (no upgrade test of an existing US-09 database).
```

## Notes

* Result: backend 188 tests with JaCoCo thresholds met; frontend 119 tests.
* New endpoints: `POST /api/comments/{id}/replies`, `PUT` / `DELETE /api/comments/{id}/like` (session required);
  `GET /api/videos/{id}/comments` stays public and returns like counts, `likedByMe` and replies.
* The Docker check caught a regression: `video_comment.video_id` had become nullable on new databases. Fixed
  (`nullable = false`) and covered by `everyCommentBelongsToAVideo`.
* Review in particular: like/unlike are idempotent (`PUT`/`DELETE`), `comment_like` rows are deleted with their
  comment or user, and the upgrade of an existing US-09 database was not tested (`ddl-auto=update` adds the new
  column and table).
