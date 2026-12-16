# Telega toolbox: acceptance inventory

Target: normal Telega, not Beta. Each row is an independently usable action. Navigation, labels, color choices, validation of inputs, and import safeguards do not count separately. All tools are local by default. Copy, share and opening a destination require a tap. These tools do not change account entitlements, Stars balance, or Telegram delivery permissions.

## Composer tools (Telega → Toolbox → Message text)

| ID | Action | Source-level acceptance |
|---|---|---|
| P01 | Split a long message into separately copyable chunks | No chunk exceeds the limit; no UTF-16 surrogate pair is split |
| P02 | Scrub pasted control characters | Normalize CRLF and preserve tabs/line breaks |
| P03 | Escape HTML entities | Escape ampersands, angle brackets and quotes |
| P04 | Escape Telegram MarkdownV2 syntax | Escape markup characters and a literal backslash |
| P05 | Validate and normalize a mention | Convert a recognized handle into `@username`; reject malformed input |
| P06 | Remove repeated lines | Preserve the first occurrence and original order |
| P07 | Remove invisible separators and bidi controls | Remove selected invisible formatting without deleting emoji joiners |
| P08 | Inspect Unicode code points | Report precise code-point sequences for the inspected text |
| P09 | Save and recover a device-local draft | Save, restore and clear after a new helper instance |

## Saved links (Telega → Toolbox → Saved links)

| ID | Action | Source-level acceptance |
|---|---|---|
| Q01 | Save a labeled Telegram link | Store normalized entry in the current account's private collection |
| Q02 | Search links | Match label, URL or tag |
| Q03 | Tag and filter bookmarks | Show only the selected tag group |
| Q04 | Pin important bookmarks | Pinned links appear before ordinary entries |
| Q05 | Open a saved destination explicitly | Dispatch only the selected, validated URL |
| Q06 | Edit a saved entry | Preserve identity and update its chosen fields |
| Q07 | Import a link from the clipboard on request | Use only an explicit paste/import action, reject invalid URLs |
| Q08 | Share the filtered collection | Export exactly the current selection via system chooser |
| Q09 | Remove a saved link | Require explicit confirmation and remove only the selected record |

## Reading tools (Telega → Toolbox → Reading tools)

| ID | Action | Source-level acceptance |
|---|---|---|
| M01 | Resize reading text | Change the reading surface font without altering the text |
| M02 | Adjust line spacing | Apply a distinct line-spacing profile without changing font size |
| M03 | Display in a monospaced typeface | Switch typeface independently of size and spacing |
| M04 | Turn on high contrast | Apply high-contrast text/background colors |
| M05 | Focus one line | Step through and visually distinguish the active line |
| M06 | Bookmark a reading position | Return to an in-session reading position; clear it when text changes |
| M07 | Find the next match | Navigate case-insensitive matches and wrap |
| M08 | Inspect document reading statistics | Count words and lines in addition to Unicode length |

## Android notification tools (Telega → Toolbox → Notification tools)

| ID | Action | Source-level acceptance |
|---|---|---|
| N01 | Inspect app notification permission | Show OS state and open the app notification page |
| N02 | Inspect a specific notification channel | Show its enabled state and open its own settings |
| N03 | Preview a local notification | Post a quiet preview only after the user taps; distinguish it from a remote push |
| N04 | Copy diagnostic summary | Export status/counts, not tokens, chat names, payloads or messages |
| N05 | Inspect background battery restrictions | Show device-local settings and open the OS control |
| N06 | Open Android notification history | Use the history view when supported; report unavailable otherwise |
| N07 | Inspect Do Not Disturb | Show system filter status and open settings, without bypassing it |
| N08 | Open notification preferences for the current account | Preserve selected account and gate on login |

## Link studio (Telega → Toolbox → Telegram link studio)

| ID | Action | Source-level acceptance |
|---|---|---|
| B01 | Remove tracking parameters from a link | Preserve Telegram payload, thread and fragment parameters |
| B02 | Construct a public message link | Validate channel name and message ID |
| B03 | Construct a private message link | Produce the correct /c/ form from explicit IDs, without fetching the chat |
| B04 | Construct a bot start link | Validate bot name/payload and preserve encoding |
| B05 | Construct a public profile link | Produce a clean public Telegram URL, unlike the composer's plain-text mention |
| B06 | Inspect the structure of a link | Show protocol/host/path without opening it; reject unsafe inputs |
| B07 | Extract Telegram links from pasted text | Identify exact hosts and exclude lookalike domains |
| B08 | Compose an encoded Telegram share link | Encode the link and accompanying text separately without sending |

## Reply templates (Telega → Toolbox → Reply templates)

| ID | Action | Source-level acceptance |
|---|---|---|
| F01 | Maintain reusable replies | Create, edit and remove the selected local reply; records survive a new screen instance |
| F02 | Organize replies by category | Filter templates by a stored category label |
| F03 | Search saved replies | Find text by title, category or body without opening each reply |
| F04 | Fill placeholders | Render a final reply from user-entered values |
| F05 | Pin favorite replies | Changes favorite status and ordering |
| F06 | Duplicate a reply | New ID with an independent, editable copy |
| F07 | Import portable templates | Parse valid input explicitly and reject invalid records |
| F08 | Export portable templates | User-controlled export; no automatic transmission |

## Time tools (Telega → Toolbox → Time tools)

| ID | Action | Source-level acceptance |
|---|---|---|
| T01 | Translate an event time between named timezones | Convert date and time together; reject ambiguous/nonexistent DST input |
| T02 | Normalize an editable media timestamp | Convert overflow minutes and reject invalid seconds |

Runtime acceptance follows the first build: launch each screen on Android, exercise operating-system features on compatible devices, and smoke-test launch, chat and notification behavior. Source-level tests are not evidence of a delivered push.
