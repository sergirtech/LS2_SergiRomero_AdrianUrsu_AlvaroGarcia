# User profile (US-03)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/user-profile`_
**Used for:** support while implementing US-03 (view and edit profile) on top of the base profile page already in
`main`.

## Prompt

Initial prompt:

```
I'm going to implement US-03 in a new branch "feature/user-profile" created from main. Based on AGENTS.md,
REQUIREMENT.md and docs/project-status.md, help me check what is still missing in main against its acceptance
criteria, and suggest how to fit the profile into the hexagonal architecture of the backend.
```

Support requested during the session:

```
- I want the profile to have a description (up to 500 characters) and an avatar, and to show how many videos the
  user has uploaded. Help me define the domain rules and the validation.
- I've decided to keep the avatar in the database, in its own table, so it stays with the user's data in
  PostgreSQL. How should I map it so it works both in H2 and PostgreSQL?
- I only want to accept PNG, JPEG and WebP up to 2 MB. How can I check the real type from the file's content
  instead of its name, and what are the risks of accepting SVG?
- Review my API design: public endpoints for a user's profile, avatar and videos, and "/me" endpoints to edit, so
  nobody can edit someone else's profile. Check that the public profile doesn't expose the email.
- When the user changes the avatar the browser keeps showing the old one. How can I avoid that without losing the
  cache?
- I'm building the frontend: the edit form in /profile and the public page /users/:userId with no edit controls.
  Help me reuse the existing hooks for the user's videos and with the error handling of the API calls.
- Help me write the backend and frontend tests so the coverage thresholds still pass, and review the decision (D24)
  and project status I'm documenting.
```

## Notes

* Result: decision D24 in `docs/decisions.md`; branch `feature/user-profile`.
* Out of scope by decision: changing the username (videos and comments store the author's name) and the lists and
  statistics of the profile page.
