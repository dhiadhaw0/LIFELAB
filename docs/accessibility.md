# Accessibility (Phase 5b)

The target is WCAG 2.2 level AA. What is checked automatically, what was fixed, and what has **not** been checked.

## Automated checks

`frontend/e2e/accessibility.spec.ts` runs [axe-core](https://github.com/dequelabs/axe-core) (rule tags `wcag2a`, `wcag2aa`,
`wcag21a`, `wcag21aa`, `wcag22aa` and `best-practice`) in a real browser, on the desktop and the mobile layout, and
fails on **any** violation of any impact level:

- the public pages (landing, login, register, forgot password);
- every page of the signed-in application (22 routes), after its data has loaded;
- pages with real content: an idea and its edit form, a challenge with a ticked day, a goal, the article editor;
- keyboard use: the first Tab stop is the "Skip to content" link and it lands on the content, and the controls reached
  by Tab show where the focus is.

Colour contrast is part of axe's rules and is evaluated on the rendered page.

## What it found, and what changed

| Finding | Fix |
|---|---|
| Colour contrast of terracotta text on its own tinted background (status badges: "Going", "Pinned", published, reading, planned, active goal...) was too low | A darker text colour for text on that tint (`--terracotta-ink`, with a light variant for dark mode) |
| Heading levels skipped from h1 to h3 on most pages (empty states, idea cards) | Empty states and idea cards use h2 |
| Links inside sentences were distinguished only by colour (Grow, Statistics, a week-objectives action) | Underlined |
| The logo and tagline of the sign-in pages were outside any landmark | Wrapped in a `header` |

Axe reported no other issue, which also means the design's cream, charcoal and terracotta contrast was already sound
for body text and controls.

## Not covered

1. **Axe finds roughly a third of accessibility problems.** It cannot judge whether labels make sense, whether a reading
   order is logical, or whether an interaction is understandable.
2. **No screen-reader pass** (NVDA, VoiceOver, TalkBack) and **no usability test with disabled people** was done.
   Live regions, focus after dialogs and after deletions, and the Markdown editor's toolbar are the places to try first.
3. Pages not in the lists above were not scanned: the public reading pages (`/p/...`, `/x/...`, `/u/...`), a book, a
   project, an experience, a public profile, the recap. They share the same components, but that is an assumption.
4. **Dark mode** has tokens in the stylesheet but nothing switches it on, so it was neither offered nor checked.
5. Zoom to 200 % and text-spacing overrides were not tested; layouts use relative units and wrap, which is expected but
   unverified.
6. **Reduced motion:** transitions are short (opacity, colour); `prefers-reduced-motion` handling was not audited.
