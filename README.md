# Evenmore

A private app for two. Chat, memories, stories, Miss You hearts, avatars, calls and notes.

## Files
- `index.html` the whole app (keep your keys inside it, see below)
- `manifest.json`, `sw.js`, `icon.svg` PWA install files
- `schema.sql` run once in Supabase > SQL Editor
- `WellbeingPlugin.java` Android only, for the Capacitor app (see comments at the top of the file)

## Setup
1. Create a Supabase project and run `schema.sql` in the SQL Editor.
2. In `index.html` set `SUPABASE_URL` and `SUPABASE_KEY` (the anon key).
3. Optional: ZEGOCLOUD `appID` for calls, `YT_KEY` for YouTube music search.
4. Deploy with GitHub Pages (Settings > Pages > main branch, root folder).

## Do not commit
Never put a ZEGOCLOUD `serverSecret` or the Supabase `service_role` key in a public repo.
For production calls, leave `serverSecret` empty and use a token URL.
