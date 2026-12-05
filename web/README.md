# KMP WinGet Website

The landing page and documentation for KMP WinGet Package Manager, built with SvelteKit and
Svelte 5. The site is prerendered to static HTML and deployed to GitHub Pages by
`.github/workflows/pages.yml`.

## Develop

```sh
npm install
npm run dev
```

The site is served under the `/kmp-winget` base path: http://localhost:5173/kmp-winget/

## Build

```sh
npm run build
npm run preview
```

The static output is written to `build/`. Every route is prerendered; there is no server runtime.

## Structure

- `src/routes/` — landing page, docs pages, docs layout and the error page.
- `src/lib/components/` — header, footer, command palette, gallery and other UI.
- `src/lib/data/` — site metadata, docs navigation and landing-page content.
- `src/lib/stores/` — theme, release metadata and UI state.
- `static/assets/` — screenshots and icons.
- `static/fonts/` — self-hosted Inter and Space Grotesk.

## Editing docs

Add a page under `src/routes/docs/<slug>/+page.svelte`, then register it in
`src/lib/data/docs.js` so the sidebar, table of contents, search palette and previous/next
links pick it up automatically. Section `id` values in the page must match the `sections`
array for that entry.

Use `resolve()` from `$app/paths` for internal links and `asset()` for files in `static/` so
the GitHub Pages base path is applied consistently.
