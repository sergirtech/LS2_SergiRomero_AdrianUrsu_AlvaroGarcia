# frontend/AGENTS.md

Rules for `frontend/` only. General rules are in the root [`AGENTS.md`](../AGENTS.md).

## Stack

React 19, TypeScript 5.9, Vite 7, Bootstrap 5, axios. Tests with Jest 30 + Testing Library (jsdom) and
`jest-fetch-mock`. ESLint 9 (flat config, `eslint.config.js`) and Prettier 3 (`.prettierrc`). CI uses Node 22.

## Commands (run from `frontend/`)

* Install: `npm ci` (use `npm install` only when changing dependencies, and commit `package-lock.json`).
* Dev server: `npm run dev` (port 5173).
* Build: `npm run build` (`tsc -b && vite build`; type errors fail the build).
* Tests (coverage on): `npm run test`; single file: `npx jest src/components/__tests__/VideoGrid.test.tsx`.
* Lint: `npm run lint` / `npm run lint-fix`. Format: `npm run format`.

**Before finishing any frontend change, run `npm run build`, `npm run test` and `npm run lint` and make sure they pass.**

## Structure

* `src/App.tsx` composes the layout (`Navbar` + `Sidebar` + main content) and owns UI state (search query, sidebar
  open). Data hooks like `src/useAllVideos.ts` call the API; components receive data as props and don't fetch.
* `src/components/` — presentational components:
  * `Navbar` — logo, search box (filters the loaded videos client-side), "Sign in" link or username + "Sign out"
    (auth state comes from `App` as props).
  * `LoginPage` / `RegisterPage` — auth forms; they call `useAuth` (`src/useAuth.tsx`).
  * `Sidebar` — navigation links; collapses to an icon rail.
  * `VideoGrid` / `VideoGridSkeleton` — responsive card grid and its loading placeholder.
  * `CommentsSection` — comments of a video inside `WatchPage` (list, form, sign-in prompt, Like and Reply for
    signed-in users, replies behind a toggle); its data comes from the `useComments` hook.
  * `VideoCard` — thumbnail from `${MEDIA_BASE_URL}/<name>.webp`, falling back to a gradient placeholder on error.
* Tests in `src/components/__tests__/*.test.tsx`.
* `src/utils/Env.ts` — the only place that reads `VITE_API_DOMAIN` / `VITE_MEDIA_DOMAIN`. In tests it is mocked
  globally in `jest.setup.ts` (`API_BASE_URL: 'other'`, `MEDIA_BASE_URL: 'development'`); that mock wins over
  `src/utils/__mocks__/Env.ts`.
* `.env.development` / `.env.production` hold non-secret Vite config only.

## Styling

* Bootstrap 5 plus custom styles in `src/App.css`. Light/dark theme is `data-bs-theme` on `<html>`, set by
  `useDarkMode` and saved in `localStorage` (`protube-theme`); an inline script in `index.html` applies it before the
  first paint.
* Accessibility: `eslint-plugin-jsx-a11y` (recommended rules) runs in `npm run lint`, and `e2e/tests/a11y.spec.ts`
  runs axe on every main page in both themes. Text needs 4.5:1 contrast on `--pt-bg`; use `--pt-focus` for focus
  rings (the yellow accent is too light on the light theme). Only disable an a11y rule with a comment saying why.
* Colours and sizes are CSS variables on `:root` at the top of `App.css` (`--pt-accent`, `--pt-bg`, ...). Change the
  theme there; don't hardcode colours in components.
* Custom classes use the `pt-` prefix (e.g. `pt-card`, `pt-sidebar`) so they never clash with Bootstrap.
* Icons are inline SVGs with `stroke="currentColor"`; don't add an icon library for a few icons.
* Import CSS only from `App.tsx` / `main.tsx`. Jest has no CSS module mapper, so a component that imports a `.css`
  file can't be tested.
  A test that renders `App` must stub it: `jest.mock('../App.css', () => ({}))` (see `src/__tests__/AppAuth.test.tsx`).

## Rules

* Build API and media URLs from `Env.ts`; never hardcode `localhost` URLs in components.
* `mockApi` (`src/testUtils`) answers by the end of the URL; prefix a key with the method (`POST /videos/1/comments`)
  when the same URL has several.
* Mock HTTP in tests with `jest-fetch-mock` (`fetchMock.resetMocks()` in `beforeEach`); tests must not hit the network.
* If a snapshot changes, check the diff is intended before updating it with `npx jest -u`.
* Jest enforces ≥90% global coverage (branches, functions, lines, statements) over every file in `src/`: every new
  component needs its own test file.
* Run Prettier only on the files you change (`npx prettier --write <files>`), not on `src/` or the whole project.

## Known issues

* `npm run lint` currently fails on `Delete ␍` errors in config files (`vite.config.ts`, `jest.setup.ts`,
  `eslint.config.js`, ...) because `core.autocrlf=true` checks them out with CRLF. This is not caused by your change;
  fix it in a dedicated PR (e.g. `"endOfLine": "auto"` in `.prettierrc` or a `.gitattributes` with `eol=lf`), not
  as part of a feature.
