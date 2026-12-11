# E2E tests (NFR-02)

Playwright tests of ProTube's golden paths, run in a real browser (Chromium) against a running app.

| Spec               | Covers                                                                               |
|--------------------|--------------------------------------------------------------------------------------|
| `auth.spec.ts`     | US-01/02: register, session kept on reload, sign out, sign in, wrong password, taken email |
| `videos.spec.ts`   | US-04/05/06: open a video from the home page, player file served, not-found state, upload an MP4 and watch it, visitors sent to sign in |
| `search.spec.ts`   | US-08: search by title, empty results, search from another page                     |
| `comments.spec.ts` | US-09/10: visitor prompt, comment, reply and like, all kept after a reload          |
| `a11y.spec.ts`     | Accessibility: axe (WCAG 2.1 A/AA) on home, login, register, watch, upload, my videos, profile and analytics, in light and dark theme; fails on serious/critical violations |

Every test registers its own user with a unique email, so the suite runs on a fresh database and again on one that
already has data. The upload test deletes its video at the end (uploads are written to the video store folder).
The catalog must have at least one video: `docker compose` imports the ones in `tooling/videos`.

## Run

```powershell
# 1. Start the app (from the repo root)
docker compose up -d --build

# 2. Run the suite (from e2e/)
npm ci
npx playwright install chromium
npm test
```

Against the dev servers instead (backend `.\mvnw.cmd spring-boot:run` + `npm run dev` in `frontend/`):

```powershell
$env:E2E_BASE_URL = 'http://localhost:5173'; npm test
```

`E2E_API_URL` overrides the API origin if it is not the same as the page (it defaults to `:8080` for `:5173`).
`npm run test:headed` shows the browser; after a failure, `test-results/` keeps a screenshot and a trace
(`npx playwright show-trace <trace.zip>`).

CI runs the suite in the `e2e` job of `.github/workflows/main.yml`, on the app started with `docker compose`.

## Notes

* The player check asks the server for the first bytes of the file with a range request (what a browser does while
  playing) and checks they are an MP4. It doesn't wait for the `<video>` to play: Playwright's Chromium has no H.264
  decoder, so that would test the browser build, not ProTube.
* `fixtures/e2e-sample.mp4` is a 2-second, 9 KB clip made with
  `ffmpeg -f lavfi -i "testsrc=size=320x180:rate=15:duration=2" -c:v libx264 -pix_fmt yuv420p -movflags +faststart`.
