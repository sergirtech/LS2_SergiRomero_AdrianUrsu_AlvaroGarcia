# Video search (US-08)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/video-search`_
**Used for:** support while moving the video search from the browser to the backend, with relevance ranking.

## Prompt

Initial prompt:

```
I'm going to implement US-08 in a new branch "feature/video-search" created from main. Today the search box only
filters the videos already loaded in the browser. Based on AGENTS.md, REQUIREMENT.md and docs/project-status.md,
help me check what the acceptance criteria need and suggest where the search fits in the hexagonal architecture of
the backend.
```

Support requested during the session:

```
- I want a video to match when every word of the query appears in its title, description, author, category or
  tags. How can I rank the results by relevance so that title matches come first?
- It has to work the same on H2 (dev and tests) and PostgreSQL (prod). Compare doing it with JPQL and LIKE against
  PostgreSQL full-text search, and tell me the trade-offs for our catalog size.
- How do I keep the pagination stable when several videos have the same score?
- For the empty query I've decided to show the whole catalog. Help me normalize the query in the domain so the
  search never fails, even with very long text or characters like % or _.
- I'm changing the frontend so the home asks the backend. How can I avoid sending one request per key, and what
  should happen when the user searches from another page or nothing matches?
- Help me write the tests for the ranking, the pagination and odd input, check the results with our real data in
  PostgreSQL, and review the decision (D25) and project status I'm documenting.
```

## Notes

* Result: decision D25 in `docs/decisions.md`; branch `feature/video-search`.
* Left for later: the query in the URL (share or reload a search), typo tolerance and plurals.
