# Video analytics (US-11)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/video-analytics`_
**Used for:** support while adding the analytics page for the user's own videos, and the view counting it needs.

## Prompt

Initial prompt:

```
I'm going to implement US-11 in a new branch "feature/video-analytics" created from main. Based on AGENTS.md,
REQUIREMENT.md and docs/project-status.md, help me check what the acceptance criteria need, which metrics we can
really show with the data we already store, and where each part fits in the hexagonal architecture of the backend.
```

Support requested during the session:

```
- I've noticed the view count of an uploaded video never changes. How can I count views so that two people watching
  at the same time both count, and what are the trade-offs if I don't deduplicate them?
- Videos can't be liked in ProTube, only comments. I've decided to show views, comments (with replies) and comment
  likes. Review whether that covers "views, comments, likes" in the acceptance criteria.
- How can I get the comment and like counts of all my videos without one query per video, and keep it working on H2
  and PostgreSQL?
- For a user without uploads I want a 200 with zero totals and an empty list, not an error. Help me check that the
  backend and the page handle it.
- I'm building the page with the totals and a table, most viewed first. Review its states (loading, error, session
  expired, empty) and its accessibility.
- I'm putting the frontend calls in their own file so I don't touch videosApi.ts, which the open US-03 and US-08
  branches also change. Is that a reasonable way to avoid merge conflicts?
- Help me write the tests for the queries, the service, the endpoints and the page, and review the decision (D27)
  and project status I'm documenting.
```

## Notes

* Result: decision D27 in `docs/decisions.md`; branch `feature/video-analytics`.
* Left for later: deduplicated views, history over time (views per day), pagination of the table.
