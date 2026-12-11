# Video likes (improvement)

**Approved on:** _pending team approval_
**Approved by:** _pending — approve in the PR of `feature/video-likes`_
**Used for:** support while adding likes to videos and removing the unused profile sections.

## Prompt

Initial prompt:

```
I'm going to add likes to videos in a new branch "feature/video-likes" created from main, and remove the
"Favourites" shortcut and the "Configuration" tab from My profile, because the team decided not to build those
pages. Based on AGENTS.md, docs/decisions.md (D25, D27) and the comment likes of US-10, help me check where each
part fits in the hexagonal backend and how to keep it consistent with what we already have.
```

Support requested during the session:

```
- I've decided to keep video likes in their own table, one per user and video, like the comment likes. Review the
  design and how to keep like/unlike idempotent with a double click.
- Imported videos already bring a like count from the videoGrabber. Help me weigh showing only ProTube likes or
  adding them on top of the imported ones, consistently with how views work (D27).
- Should the watch page read the likes from GET /api/videos/{id} or from its own endpoint that knows the viewer?
- I want the analytics to show the video likes as their own metric next to the comment likes. Check the query stays
  one per metric for all the owner's videos.
- Review the like button: visitors, pending state, errors, accessibility and the dark theme.
- What should happen with old links to /profile/favourites and /profile/configuration once they are removed?
- Help me write the tests (service, JPA adapter, HTTP, watch page, analytics) and review the decision (D29) and the
  project status I'm documenting.
```

## Notes

* Result: decision D29 in `docs/decisions.md`; branch `feature/video-likes`.
* Left for later: dislikes, a "liked videos" list, likes on the catalog cards, video likes in the E2E suite.
