// localStorage persistence, the web equivalent of the Android app's GamePrefsStore (DataStore
// Preferences) — same fields, same rule: round-by-round history is never saved, only the roster,
// the current objective, the selected game, the sort preference and the "members" text.

const STORAGE_KEY = 'basicCardScore.state.v1';

window.GameStorage = {
  load() {
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      if (!parsed || !Array.isArray(parsed.playerNames)) return null;
      return parsed;
    } catch (err) {
      return null;
    }
  },

  save(snapshot) {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(snapshot));
    } catch (err) {
      // Storage unavailable (private browsing quota, etc.) — silently skip, same as a failed
      // DataStore write on Android: the app keeps working, it just won't resume next time.
    }
  },
};
