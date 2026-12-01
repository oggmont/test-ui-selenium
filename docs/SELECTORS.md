# Selectors in ui-react-runlist

The suite finds the UI the way people do: **by role and accessible name** (design §7). Every control already has one. What doesn't is text without a role: a badge, a meta line, a count, a song's cells, a toast. Those need a stable hook, because CSS Modules hash class names on every build. For them [ui-react-runlist](https://github.com/oggmont/ui-react-runlist) carries `data-testid` attributes, shared with the TestCafe suite. Attributes only: no behavior, copy or style changes.

| `data-testid` | Element | File in ui-react-runlist | Used by (page object) |
|---|---|---|---|
| `section-favorites`, `section-songs`, `section-discover`, `section-mine`, `section-profile-favorites` | a Home or Profile section | `src/components/Section.jsx` | `HomePage`, `ProfilePage`: scoping a section's states |
| `section-count` | the count next to a section title | `src/components/Section.jsx` | `HomePage.favoritesCount()`, `mineCount()`, `ProfilePage.favoritesCount()` |
| `playlist-card`, `card-name`, `card-meta` | a playlist card, its name and meta line | `src/components/PlaylistCard.jsx` | `CardList` |
| `empty-slot` | an empty favorite slot's cell | `src/components/PlaylistCard.jsx` | (the link has a name; counted by name) |
| `song-row`, `song-number`, `song-title`, `song-sub`, `song-artist`, `song-album`, `song-time` | a song row and its cells | `src/components/SongList.jsx` | `SongTable` |
| `empty-state`, `empty-title`, `empty-text` | an empty or not-found state | `src/components/States.jsx` | `States`, `NotFoundPage` |
| `error-state`, `error-message` | a section's error with Try again | `src/components/States.jsx` | `States` |
| `field-error`, `field-hint`, `field-counter` | a field's error, hint, counter | `src/components/Field.jsx` | errors through `aria-describedby`; `PlaylistFormDialog` counters |
| `toast`, `toast-message` | the toast and its text | `src/features/toast/ToastProvider.jsx` | `Toast` |
| `account-menu-label` | name and @username in the account menu | `src/app/layout/Header.jsx` | `Header.accountMenuLabel()` |
| `add-menu`, `add-menu-item`, `add-menu-name`, `add-menu-status`, `add-menu-message` | the add menu and its entries | `src/features/playlists/AddToPlaylistMenu.jsx` | `AddMenu` |
| `replace-option`, `replace-meta` | a row of the Replace dialog and its consequence | `src/features/favorites/ReplaceFavoriteDialog.jsx` | `ReplaceDialog` |
| `form-note` | the note under the playlist form | `src/features/playlists/PlaylistFormDialog.jsx` | `PlaylistFormDialog.note()` |
| `playlist-badge`, `playlist-owner`, `playlist-description`, `playlist-meta`, `playlist-capacity`, `playlist-full`, `playlist-more` | the playlist page's header and footer texts | `src/pages/PlaylistPage.jsx` | `PlaylistPage` |
| `profile-handle`, `profile-hint` | "@username · Country", "Coming after v1" | `src/pages/ProfilePage.jsx` | `ProfilePage` |
| `discover-favorite-count` | "1 of 5" on Discover | `src/pages/DiscoverPage.jsx` | `DiscoverPage.favoritesCount()` |
| `avatar` | a person's initials | `src/components/Avatar.jsx` | `ProfilePage.avatar()` |

Everything else is located by role and name: buttons (`Favorite`, `Copy link`, `More for {name}`, `Add {song} to a playlist`), links, headings, `navigation` (`Main`, `Tabs`), `table` (`Songs in {name}`), `list` (`Your favorites`), `dialog` / `alertdialog` by title, `search`, `status`, `alert`, and fields by their `<label>`.

## The rule for adding one

1. A control must have a role and an accessible name. If it doesn't, that's an accessibility fix in the UI; locate it by role.
2. Text with a role (a heading, a status, an alert) is located by role.
3. Only text without a role or a unique name gets a `data-testid`: kebab-case, named after what it *is* (`playlist-badge`), never how it looks.
4. Add it in the UI component, keep `npm run check` green there, and list it here.

The design's Q-UT-04 asked whether to add `data-testid`s; §7 still says "The build has no `data-testid` attributes". With the attributes above in the UI, both should say they exist for text only, and that controls are still located by role and name.
