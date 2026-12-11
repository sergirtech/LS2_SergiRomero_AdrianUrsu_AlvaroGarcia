# Watch history (improvement)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/watch-history`_
**Used for:** support while building the watch history pages and cleaning up the profile shortcuts.

## Prompt

Initial prompt:

```
I'm going to build the History screens in a new branch "feature/watch-history" created from main, and remove the
"Downloaded videos", "Account" and "Help and support" shortcuts from My profile. Based on AGENTS.md and
docs/project-status.md, help me check where each part fits in the hexagonal backend and how to keep the pages in the
same style as the rest of the platform.
```

Support requested during the session:

```
- I've decided to store the history in the database instead of localStorage, one entry per user and video. Review
  the table design and how to move a video to the top when it is watched again without repeating it.
- Should the watch page record the history inside the existing views endpoint or with its own call? Help me weigh
  both, keeping visitors' views working.
- How can I make the insert safe when two tabs record the same video at the same time?
- I'm building the History page like the Analytics list (thumbnail, title, metadata), grouped by day, with remove
  and "clear all". Review its states (loading, error, empty, expired session) and its accessibility.
- Check the page in light mode, dark mode and on a phone, and tell me what doesn't look right.
- Help me write the tests (service, JPA adapter, HTTP, page, API client) and review the decision (D28) and the
  project status I'm documenting.
```

## Notes

* Result: decision D28 in `docs/decisions.md`; branch `feature/watch-history`.
* Left for later: pausing the history, searching in it, resume position; history in the E2E suite.
