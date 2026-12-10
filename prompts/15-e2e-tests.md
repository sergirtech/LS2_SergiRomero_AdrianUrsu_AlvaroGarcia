# E2E tests of the golden paths (NFR-02)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/e2e-tests`_
**Used for:** support while adding the Playwright E2E suite and running it in CI on the app started with
`docker compose`.

## Prompt

Initial prompt:

```
I'm going to add the E2E tests that NFR-02 asks for, in a new branch "feature/e2e-tests" created from main. Based on
AGENTS.md, REQUIREMENT.md and docs/project-status.md, help me check which golden paths the suite must cover
(authentication, upload/playback, search, comments) and how to run it against a fresh environment in CI.
```

Support requested during the session:

```
- I've chosen Playwright and a separate e2e/ package, so its specs don't mix with the Jest tests of the frontend.
  Review whether that structure and the config (base URL from an env var, retries only in CI) are reasonable.
- How can each test be independent of the data already in the database, so the suite works on a fresh database
  and when it runs again?
- Help me find stable selectors (roles and labels) for the auth forms, the navbar account panel, the upload form
  and the comments, instead of CSS classes.
- Headless Chromium can't decode H.264. How can I still check that the player gets a playable MP4?
- The upload test writes into the video store folder. How do I clean it up, and which small MP4 can I commit as a
  fixture?
- Help me add a CI job that starts the app with docker compose, waits for it and runs the suite, with logs and the
  Playwright report when it fails.
- Review the README of the suite and the project status I'm documenting.
```

## Notes

* Result: `e2e/` (12 tests), `e2e` job in `.github/workflows/main.yml`; branch `feature/e2e-tests`.
* Left for later: analytics and profile pages in the E2E suite, other browsers (Firefox, WebKit).
