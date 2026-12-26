// Basic Card Score — PWA replica of the Android app. Plain vanilla JS, no framework, no build
// step: a full re-render happens only on structural changes (screen switch, add/remove player,
// end round, new game, game selection); continuous typing (names, scores, target) patches the
// DOM directly instead, so inputs never lose focus mid-keystroke — see MIN_PLAYERS/BELOTE_BONUS
// and the render()/patch* split below.

const APP_VERSION = '1.0.0';
const MIN_PLAYERS = 2;
const BELOTE_BONUS = 20;
const ROUND_COLORS = ['#e8483c', '#1fa6a0', '#f2780c', '#f2b705'];

const ICONS = {
  back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4L4 12L11 20"/><path d="M4.5 12H20"/></svg>',
  close: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M6 6L18 18"/><path d="M18 6L6 18"/></svg>',
  moreVert: '<svg viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="5" r="2"/><circle cx="12" cy="12" r="2"/><circle cx="12" cy="19" r="2"/></svg>',
  plus: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M12 5V19"/><path d="M5 12H19"/></svg>',
};

/** One round's raw text + whether the team declared "belote" (Belote only) — mirrors
 *  RoundEntry in GameViewModel.kt. */
function makeRound(text, hasBelote) {
  return { text: String(text), hasBelote: !!hasBelote };
}

function roundValue(round) {
  const base = parseInt(round.text, 10);
  return (Number.isNaN(base) ? 0 : base) + (round.hasBelote ? BELOTE_BONUS : 0);
}

function makePlayer(id, name) {
  return { id, name, members: '', rounds: [], pendingInput: '', pendingBelote: false };
}

function playerTotal(player) {
  return player.rounds.reduce((sum, r) => sum + roundValue(r), 0);
}

/** Keeps digits and, when allowNegative, a single leading "-" — ported from
 *  PlayerRow.kt's sanitizeScoreInput. */
function sanitizeScoreInput(raw, allowNegative, maxDigits) {
  const limit = maxDigits || Infinity;
  const digits = raw.replace(/[^0-9]/g, '').slice(0, limit);
  return allowNegative && raw.trim().startsWith('-') ? `-${digits}` : digits;
}

/** A Belote deal always totals 162 points between the two teams, except for a declared "capot"
 *  (252) — ported from BeloteScoreTable.kt's isValidBeloteRoundScore. */
function isValidBeloteRoundScore(sanitized) {
  if (sanitized === '') return true;
  const value = parseInt(sanitized, 10);
  if (Number.isNaN(value)) return false;
  return value <= 162 || value === 252;
}

function hexToRgba(hex, alpha) {
  const r = parseInt(hex.slice(1, 3), 16);
  const g = parseInt(hex.slice(3, 5), 16);
  const b = parseInt(hex.slice(5, 7), 16);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function joinNames(names) {
  if (names.length === 1) return names[0];
  if (typeof Intl !== 'undefined' && Intl.ListFormat) {
    try {
      return new Intl.ListFormat(window.CURRENT_LOCALE, { style: 'long', type: 'conjunction' }).format(names);
    } catch (err) {
      // fall through to manual join below
    }
  }
  // Last-resort join for the handful of browsers without Intl.ListFormat — no translated key,
  // kept ASCII-safe on purpose (never reached by any currently supported browser).
  return `${names.slice(0, -1).join(', ')} & ${names[names.length - 1]}`;
}

// ---------------------------------------------------------------------------------------------
// State — mirrors GameViewModel's fields.
// ---------------------------------------------------------------------------------------------

const state = {
  screen: 'home', // 'home' | 'score'
  sortMode: 'CATEGORY', // 'CATEGORY' | 'ALPHABETICAL'
  selectedGameId: null,
  targetScoreInput: '200',
  players: [],
  gameInProgress: false,
  pendingGameSwitchId: null,
  nextId: 1,
  overflowOpen: false,
  dialog: null, // null | 'about' | 'license'
};

function selectedGame() {
  return state.selectedGameId ? window.gameById(state.selectedGameId) : null;
}

function targetScore() {
  const n = parseInt(state.targetScoreInput, 10);
  return Number.isFinite(n) && n > 0 ? n : 0;
}

function totals() {
  return state.players.map(playerTotal);
}

function roundsPlayed() {
  return state.players.reduce((max, p) => Math.max(max, p.rounds.length), 0);
}

function isGameOver() {
  const game = selectedGame();
  if (!game) return false;
  return window.RulesEngine.isGameOver(game, totals(), roundsPlayed(), targetScore());
}

function winners() {
  const game = selectedGame();
  if (!game) return [];
  const indices = window.RulesEngine.winnerIndices(game, totals(), roundsPlayed(), targetScore());
  return indices.map((i) => state.players[i]);
}

function hasGameInProgress() {
  return !!selectedGame() && state.gameInProgress;
}

// ---------------------------------------------------------------------------------------------
// Actions — mirrors GameViewModel's methods.
// ---------------------------------------------------------------------------------------------

function addPlayer(name) {
  const game = selectedGame();
  if (name === undefined && game && game.teamsMode) return;
  const id = state.nextId++;
  const playerName = name !== undefined ? name : t('player_name_default', id);
  state.players.push(makePlayer(id, playerName));
  syncDynamicRoundsTarget();
}

function removePlayer(id) {
  if (isGameOver()) return;
  if (state.players.length <= MIN_PLAYERS) return;
  state.players = state.players.filter((p) => p.id !== id);
  syncDynamicRoundsTarget();
  render();
  persist();
}

function syncDynamicRoundsTarget() {
  const game = selectedGame();
  if (game && game.endCondition === 'fixed_rounds' && game.defaultRounds === 0) {
    state.targetScoreInput = String(Math.max(state.players.length, roundsPlayed()));
  }
}

function endRound() {
  if (isGameOver()) return;
  state.players.forEach((p) => {
    const value = parseInt(p.pendingInput.trim(), 10);
    p.rounds.push(makeRound(Number.isNaN(value) ? 0 : value, p.pendingBelote));
    p.pendingInput = '';
    p.pendingBelote = false;
  });
  state.gameInProgress = true;
  syncDynamicRoundsTarget();
  render();
  persist();
}

function startNewGame() {
  state.players.forEach((p) => {
    p.rounds = [];
    p.pendingInput = '';
    p.pendingBelote = false;
  });
  state.gameInProgress = false;
  syncDynamicRoundsTarget();
  render();
  persist();
}

function complementaryTeammate(player) {
  const game = selectedGame();
  if (!game || !game.autoComputeSecondScore || state.players.length !== 2) return null;
  return state.players.find((p) => p !== player) || null;
}

function complementaryValue(entered) {
  const value = parseInt(entered, 10);
  if (Number.isNaN(value)) return '';
  const total = value === 252 ? 252 : 162;
  return String(total - value);
}

function setPendingScore(player, sanitizedValue) {
  player.pendingInput = sanitizedValue;
  const mate = complementaryTeammate(player);
  if (mate) mate.pendingInput = complementaryValue(sanitizedValue);
}

function setRoundScore(player, index, sanitizedValue) {
  if (player.rounds[index]) player.rounds[index].text = sanitizedValue;
  const mate = complementaryTeammate(player);
  if (mate && mate.rounds[index]) mate.rounds[index].text = complementaryValue(sanitizedValue);
}

function setPendingBelote(player, checked) {
  player.pendingBelote = checked;
  if (checked) state.players.forEach((p) => { if (p !== player) p.pendingBelote = false; });
}

function setRoundBelote(player, index, checked) {
  if (player.rounds[index]) player.rounds[index].hasBelote = checked;
  if (checked) {
    state.players.forEach((p) => {
      if (p !== player && p.rounds[index]) p.rounds[index].hasBelote = false;
    });
  }
}

function isDefaultName(player, index) {
  return (
    player.name === t('player_name_default', player.id) ||
    player.name === t('team_name_default', index + 1)
  );
}

function applyTeamsRoster() {
  while (state.players.length > 2) state.players.pop();
  state.players.forEach((player, index) => {
    if (isDefaultName(player, index)) player.name = t('team_name_default', index + 1);
  });
}

function resetDefaultPlayerNames() {
  state.players.forEach((player, index) => {
    if (isDefaultName(player, index)) player.name = t('player_name_default', player.id);
  });
}

function applySelectGame(game) {
  const current = selectedGame();
  if (!current || current.id !== game.id) {
    state.targetScoreInput =
      game.endCondition === 'target'
        ? String(game.defaultTarget)
        : String(game.defaultRounds > 0 ? game.defaultRounds : state.players.length);
    if (game.teamsMode) applyTeamsRoster();
    else resetDefaultPlayerNames();
  }
  state.selectedGameId = game.id;
  state.screen = 'score';
}

function requestSelectGame(game) {
  const current = selectedGame();
  if (current && current.id !== game.id && hasGameInProgress()) {
    state.pendingGameSwitchId = game.id;
  } else {
    applySelectGame(game);
  }
  render();
  persist();
}

function confirmGameSwitch() {
  const game = state.pendingGameSwitchId ? window.gameById(state.pendingGameSwitchId) : null;
  if (!game) return;
  startNewGameSilently();
  applySelectGame(game);
  state.pendingGameSwitchId = null;
  render();
  persist();
}

function startNewGameSilently() {
  state.players.forEach((p) => {
    p.rounds = [];
    p.pendingInput = '';
    p.pendingBelote = false;
  });
  state.gameInProgress = false;
}

function cancelGameSwitch() {
  state.pendingGameSwitchId = null;
  render();
}

function openHome() {
  state.screen = 'home';
  render();
  persist();
}

// ---------------------------------------------------------------------------------------------
// Persistence
// ---------------------------------------------------------------------------------------------

let persistTimer = null;
function persist() {
  clearTimeout(persistTimer);
  persistTimer = setTimeout(() => {
    window.GameStorage.save({
      playerNames: state.players.map((p) => p.name),
      targetScore: targetScore() || parseInt(state.targetScoreInput, 10) || 0,
      selectedGameId: state.selectedGameId,
      sortMode: state.sortMode,
      gameInProgress: state.gameInProgress,
      teamMembers: state.players.map((p) => p.members),
    });
  }, 400);
}

function loadInitialState() {
  const saved = window.GameStorage.load();
  if (saved) {
    state.targetScoreInput = String(saved.targetScore || 0);
    (saved.playerNames || []).forEach((name, index) => {
      addPlayer(name);
      state.players[state.players.length - 1].members = (saved.teamMembers || [])[index] || '';
    });
    state.selectedGameId = saved.selectedGameId || null;
    state.sortMode = saved.sortMode === 'ALPHABETICAL' ? 'ALPHABETICAL' : 'CATEGORY';
    state.gameInProgress = !!saved.gameInProgress;
    state.screen = 'home';
  } else {
    addPlayer();
    addPlayer();
  }
}

// ---------------------------------------------------------------------------------------------
// Rendering
// ---------------------------------------------------------------------------------------------

const root = document.getElementById('app');

function render() {
  root.innerHTML = state.screen === 'home' ? renderHomeHtml() : renderScoreHtml();
  wireGlobalDialogs();
  if (state.screen === 'home') wireHome();
  else wireScore();
}

function logoHtml(compact = false) {
  return `
    <div class="logo-row">
      <img class="logo-mark" src="icons/icon-192.png" alt="" />
      <div class="logo-text">
        <p class="logo-title">${t('logo_title')}</p>
        <p class="logo-subtitle">${t(compact ? 'logo_subtitle_compact' : 'logo_subtitle')}</p>
      </div>
    </div>`;
}

function categoryTitleKey(category) {
  return (
    { score_race: 'category_score_race', low_score: 'category_low_score', tricks_and_bids: 'category_tricks_and_bids', teams: 'category_teams' }[
      category
    ] || category
  );
}

function ruleSummary(game) {
  if (game.endCondition === 'target') {
    return game.winDirection === 'highest'
      ? t('rule_summary_target_highest', game.defaultTarget)
      : t('rule_summary_target_lowest', game.defaultTarget);
  }
  if (game.defaultRounds > 0) {
    return game.winDirection === 'highest'
      ? t('rule_summary_fixed_rounds_highest', game.defaultRounds)
      : t('rule_summary_fixed_rounds_lowest', game.defaultRounds);
  }
  return t('rule_summary_fixed_rounds_players_lowest');
}

const LIBERAPAY_URL = 'https://liberapay.com/Thorvald-FR';
const GITHUB_SPONSORS_URL = 'https://github.com/sponsors/Thorvald-FR';

function overflowMenuHtml() {
  return `
    <div class="overflow-wrap">
      <button class="icon-button" id="btn-overflow" aria-label="${t('menu_open')}">${ICONS.moreVert}</button>
      ${
        state.overflowOpen
          ? `<div class="dropdown-menu" id="overflow-menu">
              <button data-action="show-about">${t('menu_about')}</button>
              <button data-action="show-license">${t('menu_license')}</button>
              <a href="${LIBERAPAY_URL}" target="_blank" rel="noopener">${t('menu_support_liberapay')}</a>
              <a href="${GITHUB_SPONSORS_URL}" target="_blank" rel="noopener">${t('menu_support_github_sponsors')}</a>
            </div>`
          : ''
      }
    </div>`;
}

function renderHomeHtml() {
  const resumeGame = hasGameInProgress() ? selectedGame() : null;

  let listHtml = '';
  if (state.sortMode === 'CATEGORY') {
    window.CATEGORY_ORDER.forEach((category) => {
      const games = window.GAME_CATALOG.filter((g) => g.category === category);
      if (games.length === 0) return;
      listHtml += `<div class="category-header">${t(categoryTitleKey(category)).toUpperCase()}</div>`;
      games.forEach((game) => {
        listHtml += gameRowHtml(game);
      });
    });
  } else {
    [...window.GAME_CATALOG]
      .sort((a, b) => a.displayName.localeCompare(b.displayName))
      .forEach((game) => {
        listHtml += gameRowHtml(game);
      });
  }

  return `
    <div class="top-row">
      ${logoHtml()}
      ${overflowMenuHtml()}
    </div>
    <div class="sort-toggle">
      <button data-sort="CATEGORY" class="${state.sortMode === 'CATEGORY' ? 'selected' : ''}">${t('sort_by_category')}</button>
      <button data-sort="ALPHABETICAL" class="${state.sortMode === 'ALPHABETICAL' ? 'selected' : ''}">${t('sort_alphabetical')}</button>
    </div>
    ${
      resumeGame
        ? `<button class="resume-card" data-action="resume">${t('resume_game_banner', resumeGame.displayName)}</button>`
        : ''
    }
    ${listHtml}
    ${dialogsHtml()}
  `;
}

function gameRowHtml(game) {
  return `
    <button class="game-row" data-game="${game.id}">
      <p class="game-name">${escapeHtml(game.displayName)}</p>
      <p class="game-rule">${ruleSummary(game)}</p>
    </button>`;
}

function dialogsHtml() {
  let html = '';
  if (state.dialog === 'about') {
    html += `
      <div class="dialog-backdrop" id="dialog-backdrop">
        <div class="dialog-box">
          <h2 class="dialog-title">${t('about_dialog_title')}</h2>
          <p class="dialog-version">${t('about_version_label', APP_VERSION)}</p>
          <div class="dialog-body">${escapeHtml(t('about_text'))}</div>
          <div class="dialog-actions"><button data-action="close-dialog">${t('license_dialog_close')}</button></div>
        </div>
      </div>`;
  } else if (state.dialog === 'license') {
    html += `
      <div class="dialog-backdrop" id="dialog-backdrop">
        <div class="dialog-box">
          <h2 class="dialog-title">${t('license_dialog_title')}</h2>
          <div class="dialog-body">${escapeHtml(t('license_text'))}</div>
          <div class="dialog-actions"><button data-action="close-dialog">${t('license_dialog_close')}</button></div>
        </div>
      </div>`;
  }
  if (state.pendingGameSwitchId) {
    html += `
      <div class="dialog-backdrop" id="switch-backdrop">
        <div class="dialog-box">
          <h2 class="dialog-title">${t('switch_game_dialog_title')}</h2>
          <div class="dialog-body" style="white-space: normal;">${escapeHtml(t('switch_game_dialog_message'))}</div>
          <div class="dialog-actions">
            <button class="secondary" data-action="cancel-switch">${t('switch_game_dialog_cancel')}</button>
            <button data-action="confirm-switch">${t('switch_game_dialog_confirm')}</button>
          </div>
        </div>
      </div>`;
  }
  return html;
}

function escapeHtml(str) {
  const div = document.createElement('div');
  div.textContent = str;
  return div.innerHTML;
}

function wireHome() {
  const overflowBtn = document.getElementById('btn-overflow');
  if (overflowBtn) {
    overflowBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      state.overflowOpen = !state.overflowOpen;
      render();
    });
  }
  if (state.overflowOpen) {
    document.addEventListener('click', closeOverflowOnce, { once: true });
    const aboutBtn = root.querySelector('[data-action="show-about"]');
    const licenseBtn = root.querySelector('[data-action="show-license"]');
    if (aboutBtn) aboutBtn.addEventListener('click', () => { state.overflowOpen = false; state.dialog = 'about'; render(); });
    if (licenseBtn) licenseBtn.addEventListener('click', () => { state.overflowOpen = false; state.dialog = 'license'; render(); });
  }

  root.querySelectorAll('[data-sort]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.sortMode = btn.dataset.sort;
      render();
      persist();
    });
  });

  const resumeBtn = root.querySelector('[data-action="resume"]');
  if (resumeBtn) resumeBtn.addEventListener('click', () => requestSelectGame(selectedGame()));

  root.querySelectorAll('[data-game]').forEach((btn) => {
    btn.addEventListener('click', () => requestSelectGame(window.gameById(btn.dataset.game)));
  });
}

function closeOverflowOnce() {
  if (state.overflowOpen) {
    state.overflowOpen = false;
    render();
  }
}

function wireGlobalDialogs() {
  const closeBtn = root.querySelector('[data-action="close-dialog"]');
  if (closeBtn) closeBtn.addEventListener('click', () => { state.dialog = null; render(); });
  const backdrop = document.getElementById('dialog-backdrop');
  if (backdrop) {
    backdrop.addEventListener('click', (e) => {
      if (e.target === backdrop) { state.dialog = null; render(); }
    });
  }
  const cancelSwitch = root.querySelector('[data-action="cancel-switch"]');
  if (cancelSwitch) cancelSwitch.addEventListener('click', cancelGameSwitch);
  const confirmSwitch = root.querySelector('[data-action="confirm-switch"]');
  if (confirmSwitch) confirmSwitch.addEventListener('click', confirmGameSwitch);
}

// --- Score screen -------------------------------------------------------------------------

function renderScoreHtml() {
  const game = selectedGame();
  const gameOver = isGameOver();
  const theWinners = winners();
  const winnerIds = new Set(theWinners.map((p) => p.id));
  const played = roundsPlayed();

  let targetRow = '';
  if (game) {
    const isDynamicRounds = game.endCondition === 'fixed_rounds' && game.defaultRounds === 0;
    const label =
      game.endCondition === 'fixed_rounds'
        ? t('rounds_count_label')
        : game.winDirection === 'lowest'
          ? t('target_score_label_lowest')
          : t('target_score_label');
    const locked = gameOver || (game.endCondition === 'fixed_rounds' && isDynamicRounds);
    targetRow = `
      <p class="game-title">${escapeHtml(game.displayName)}</p>
      <div class="target-row">
        <div class="target-field">
          <label>${label}</label>
          <input id="target-input" type="text" inputmode="numeric" value="${escapeHtml(state.targetScoreInput)}" ${locked ? 'readonly' : ''} />
        </div>
        <div class="rounds-indicator">
          <div class="label">${t('rounds_played_label')}</div>
          <div class="count" id="rounds-played-count">${played}</div>
        </div>
      </div>`;
  }

  let bannerHtml = '';
  if (gameOver && theWinners.length > 0) {
    bannerHtml =
      theWinners.length === 1
        ? `<p class="winner-banner">${t('winner_banner', escapeHtml(theWinners[0].name))}</p>`
        : `<p class="winner-banner">${t('winner_banner_tie', escapeHtml(joinNames(theWinners.map((p) => p.name))))}</p>`;
  }

  let bodyHtml;
  if (game && game.hasBeloteBonus && state.players.length === 2) {
    bodyHtml = beloteTableHtml(game, gameOver, winnerIds);
  } else {
    bodyHtml = `<div class="player-list">${state.players
      .map((p) => playerRowHtml(p, game, gameOver, winnerIds.has(p.id)))
      .join('')}</div>`;
  }

  let bottomHtml;
  if (gameOver) {
    bottomHtml = `<button class="new-game-btn" data-action="new-game">${t('new_game')}</button>`;
  } else if (game && game.teamsMode) {
    bottomHtml = `<div class="bottom-row end-only"><button class="end-round-btn" data-action="end-round">${t('end_round')}</button></div>`;
  } else {
    bottomHtml = `
      <div class="bottom-row">
        <button class="add-player-btn" data-action="add-player">
          <span class="plus-circle">${ICONS.plus}</span>
          <span class="label">${t('add_player')}</span>
        </button>
        <button class="end-round-btn" data-action="end-round">${t('end_round')}</button>
      </div>`;
  }

  const podium = gameOver && state.players.length >= 3 ? podiumHtml(game) : '';

  return `
    <div class="score-top-row">
      <button class="icon-button" id="btn-back" aria-label="${t('back_to_home')}">${ICONS.back}</button>
      ${logoHtml(true)}
    </div>
    ${targetRow}
    ${bannerHtml}
    ${bodyHtml}
    ${bottomHtml}
    ${gameOver ? '<canvas id="sparkle-canvas"></canvas>' : ''}
    ${podium}
    ${dialogsHtml()}
  `;
}

function playerRowHtml(player, game, isLocked, isWinner) {
  const total = playerTotal(player);
  const allowNegative = game ? game.allowNegativeScores : false;
  const showMembers = game ? game.teamsMode : false;
  const canRemove = !isLocked && state.players.length > MIN_PLAYERS;
  const nameClass = isWinner ? 'winner' : isLocked ? 'locked' : '';
  const totalClass = isWinner ? 'winner' : isLocked ? 'locked' : '';

  const chips = player.rounds
    .map((r, i) => roundChipHtml(r, i, player.id, isLocked, allowNegative))
    .join('');
  const pendingChip = isLocked ? '' : pendingChipHtml(player.id, player.pendingInput);

  return `
    <div class="player-row" data-player="${player.id}">
      <div class="player-name-wrap">
        <input class="player-name-input ${nameClass}" data-field="name" data-player="${player.id}"
          value="${escapeHtml(player.name)}" ${isLocked ? 'readonly' : ''} />
        ${
          canRemove
            ? `<button class="remove-player-btn" data-action="remove-player" data-player="${player.id}" aria-label="${t('remove_player')}">${ICONS.close}</button>`
            : ''
        }
      </div>
      ${
        showMembers
          ? `<input class="members-field" data-field="members" data-player="${player.id}" value="${escapeHtml(player.members)}" placeholder="${t('team_members_hint')}" ${isLocked ? 'readonly' : ''} />`
          : ''
      }
      <div class="totals-row">
        <span class="total-value ${totalClass}" id="total-${player.id}">${total}</span>
        <span class="points-suffix">${t('points_suffix')}</span>
        <div class="round-history">${chips}${pendingChip}</div>
      </div>
    </div>`;
}

function roundChipHtml(round, index, playerId, isLocked, allowNegative) {
  const color = ROUND_COLORS[index % ROUND_COLORS.length];
  const bg = isLocked ? hexToRgba(color, 0.25) : color;
  if (isLocked) {
    return `<div class="round-chip locked" style="background-color: ${bg};"><span class="chip-value">${escapeHtml(round.text)}</span></div>`;
  }
  return `
    <div class="round-chip" style="background-color: ${bg};">
      <input type="text" inputmode="numeric" value="${escapeHtml(round.text)}"
        data-round-input data-player="${playerId}" data-round-index="${index}" data-allow-negative="${allowNegative}" />
    </div>`;
}

function pendingChipHtml(playerId, value) {
  return `
    <div class="round-input-chip">
      ${value === '' ? '<span class="plus-hint">+</span>' : ''}
      <input type="text" inputmode="numeric" value="${escapeHtml(value)}" data-pending-input data-player="${playerId}" />
    </div>`;
}

function beloteTableHtml(game, isLocked, winnerIds) {
  const teamA = state.players[0];
  const teamB = state.players[1];
  const rounds = teamA.rounds.length;

  let rowsHtml = '';
  for (let i = 0; i < rounds; i++) {
    rowsHtml += `
      <div class="belote-round-row">
        ${beloteScoreCellHtml(teamA, i, isLocked)}
        ${beloteScoreCellHtml(teamB, i, isLocked)}
      </div>`;
  }
  if (!isLocked) {
    rowsHtml += `
      <div class="belote-round-row">
        ${belotePendingCellHtml(teamA)}
        ${belotePendingCellHtml(teamB)}
      </div>`;
  }

  return `
    <div class="belote-table">
      <div class="belote-header-row">
        ${beloteTeamHeaderHtml(teamA, isLocked, winnerIds.has(teamA.id))}
        ${beloteTeamHeaderHtml(teamB, isLocked, winnerIds.has(teamB.id))}
      </div>
      <div class="belote-labels-row">
        <div class="belote-col-labels"><span class="belote-label">${t('belote_column_label')}</span><span class="score-label">${t('score_column_label')}</span></div>
        <div class="belote-col-labels"><span class="belote-label">${t('belote_column_label')}</span><span class="score-label">${t('score_column_label')}</span></div>
      </div>
      ${rowsHtml}
    </div>`;
}

function beloteTeamHeaderHtml(team, isLocked, isWinner) {
  const nameClass = isWinner ? 'winner' : isLocked ? 'locked' : '';
  return `
    <div class="belote-team-header">
      <input class="team-name-input ${nameClass}" data-field="name" data-player="${team.id}" value="${escapeHtml(team.name)}" ${isLocked ? 'readonly' : ''} />
      <input class="members-field" data-field="members" data-player="${team.id}" value="${escapeHtml(team.members)}" placeholder="${t('team_members_hint')}" ${isLocked ? 'readonly' : ''} />
      <div class="totals-row">
        <span class="total-value ${nameClass}" id="total-${team.id}">${playerTotal(team)}</span>
        <span class="points-suffix">${t('points_suffix')}</span>
      </div>
    </div>`;
}

function beloteScoreCellHtml(team, index, isLocked) {
  const round = team.rounds[index];
  const color = ROUND_COLORS[index % ROUND_COLORS.length];
  if (isLocked) {
    return `
      <div class="belote-cell">
        <input type="checkbox" disabled ${round.hasBelote ? 'checked' : ''} />
        <div class="belote-score-box locked" style="background-color: ${hexToRgba(color, 0.25)};"><span class="chip-value">${escapeHtml(round.text)}</span></div>
      </div>`;
  }
  return `
    <div class="belote-cell">
      <input type="checkbox" data-belote-toggle data-player="${team.id}" data-round-index="${index}" ${round.hasBelote ? 'checked' : ''} />
      <div class="belote-score-box" style="background-color: ${color};">
        <input type="text" inputmode="numeric" value="${escapeHtml(round.text)}"
          data-belote-round-input data-player="${team.id}" data-round-index="${index}" />
      </div>
    </div>`;
}

function belotePendingCellHtml(team) {
  return `
    <div class="belote-cell">
      <input type="checkbox" data-belote-pending-toggle data-player="${team.id}" ${team.pendingBelote ? 'checked' : ''} />
      <div class="belote-score-box pending">
        ${team.pendingInput === '' ? '<span class="plus-hint">+</span>' : ''}
        <input type="text" inputmode="numeric" value="${escapeHtml(team.pendingInput)}" data-belote-pending-input data-player="${team.id}" />
      </div>
    </div>`;
}

function podiumHtml(game) {
  const direction = game ? game.winDirection : 'highest';
  const sorted = [...state.players].sort((a, b) =>
    direction === 'highest' ? playerTotal(b) - playerTotal(a) : playerTotal(a) - playerTotal(b),
  );
  const groups = [];
  sorted.forEach((p) => {
    const last = groups[groups.length - 1];
    if (last && playerTotal(last[0]) === playerTotal(p)) last.push(p);
    else groups.push([p]);
  });
  const top3 = groups.slice(0, 3);
  const medalVars = ['var(--primary)', 'var(--secondary)', 'var(--tertiary)'];
  const stepHeights = [84, 64, 52];
  const displayOrder = [1, 0, 2].filter((i) => i < top3.length);

  const steps = displayOrder
    .map((rankIndex) => {
      const group = top3[rankIndex];
      const name = joinNames(group.map((p) => p.name));
      const score = playerTotal(group[0]);
      return `
        <div class="podium-step">
          <span class="step-name">${escapeHtml(name)}</span>
          <div class="step-block" style="height: ${stepHeights[rankIndex]}px; background: ${medalVars[rankIndex]};">
            <span class="step-rank">${rankIndex + 1}</span>
          </div>
          <span class="step-score">${score} ${t('points_suffix')}</span>
        </div>`;
    })
    .join('');

  return `
    <div class="podium-overlay">
      <div class="podium-card">
        <div class="podium-row">${steps}</div>
      </div>
    </div>`;
}

// --- Score screen wiring -------------------------------------------------------------------

function wireScore() {
  const backBtn = document.getElementById('btn-back');
  if (backBtn) backBtn.addEventListener('click', openHome);

  const targetInput = document.getElementById('target-input');
  if (targetInput) {
    targetInput.addEventListener('input', () => {
      const wasOver = isGameOver();
      state.targetScoreInput = targetInput.value.replace(/[^0-9]/g, '').slice(0, 4);
      targetInput.value = state.targetScoreInput;
      if (isGameOver() !== wasOver) {
        render();
      }
      persist();
    });
  }

  root.querySelectorAll('[data-field="name"]').forEach((input) => {
    input.addEventListener('input', () => {
      const player = state.players.find((p) => p.id === Number(input.dataset.player));
      if (player) player.name = input.value;
      persist();
    });
  });

  root.querySelectorAll('[data-field="members"]').forEach((input) => {
    input.addEventListener('input', () => {
      const player = state.players.find((p) => p.id === Number(input.dataset.player));
      if (player) player.members = input.value;
      persist();
    });
  });

  root.querySelectorAll('[data-round-input]').forEach((input) => {
    input.addEventListener('input', () => {
      const player = state.players.find((p) => p.id === Number(input.dataset.player));
      if (!player) return;
      const allowNegative = input.dataset.allowNegative === 'true';
      const sanitized = sanitizeScoreInput(input.value, allowNegative, 3);
      input.value = sanitized;
      const wasOver = isGameOver();
      setRoundScore(player, Number(input.dataset.roundIndex), sanitized);
      if (isGameOver() !== wasOver) {
        render();
        return;
      }
      patchTotal(player.id);
      const mate = complementaryTeammate(player);
      if (mate) {
        const mateInput = root.querySelector(
          `[data-round-input][data-player="${mate.id}"][data-round-index="${input.dataset.roundIndex}"]`,
        );
        if (mateInput) mateInput.value = mate.rounds[Number(input.dataset.roundIndex)].text;
        patchTotal(mate.id);
      }
      persist();
    });
  });

  root.querySelectorAll('[data-pending-input]').forEach((input) => {
    input.addEventListener('input', () => {
      const player = state.players.find((p) => p.id === Number(input.dataset.player));
      if (!player) return;
      const allowNegative = selectedGame() ? selectedGame().allowNegativeScores : false;
      const sanitized = sanitizeScoreInput(input.value, allowNegative);
      input.value = sanitized;
      setPendingScore(player, sanitized);
      const mate = complementaryTeammate(player);
      if (mate) {
        const mateInput = root.querySelector(`[data-pending-input][data-player="${mate.id}"]`);
        if (mateInput) mateInput.value = mate.pendingInput;
      }
      togglePlusHint(input, sanitized);
    });
  });

  root.querySelectorAll('[data-belote-round-input]').forEach((input) => {
    input.addEventListener('input', () => {
      const player = state.players.find((p) => p.id === Number(input.dataset.player));
      if (!player) return;
      const sanitized = sanitizeScoreInput(input.value, false, 3);
      if (!isValidBeloteRoundScore(sanitized)) {
        input.value = player.rounds[Number(input.dataset.roundIndex)].text;
        return;
      }
      input.value = sanitized;
      const wasOver = isGameOver();
      setRoundScore(player, Number(input.dataset.roundIndex), sanitized);
      if (isGameOver() !== wasOver) {
        render();
        return;
      }
      patchTotal(player.id);
      const mate = complementaryTeammate(player);
      if (mate) {
        const mateInput = root.querySelector(
          `[data-belote-round-input][data-player="${mate.id}"][data-round-index="${input.dataset.roundIndex}"]`,
        );
        if (mateInput) mateInput.value = mate.rounds[Number(input.dataset.roundIndex)].text;
        patchTotal(mate.id);
      }
      persist();
    });
  });

  root.querySelectorAll('[data-belote-pending-input]').forEach((input) => {
    input.addEventListener('input', () => {
      const player = state.players.find((p) => p.id === Number(input.dataset.player));
      if (!player) return;
      const sanitized = sanitizeScoreInput(input.value, false, 3);
      if (!isValidBeloteRoundScore(sanitized)) {
        input.value = player.pendingInput;
        return;
      }
      input.value = sanitized;
      setPendingScore(player, sanitized);
      const mate = complementaryTeammate(player);
      if (mate) {
        const mateInput = root.querySelector(`[data-belote-pending-input][data-player="${mate.id}"]`);
        if (mateInput) mateInput.value = mate.pendingInput;
      }
      togglePlusHint(input, sanitized);
    });
  });

  root.querySelectorAll('[data-belote-toggle]').forEach((checkbox) => {
    checkbox.addEventListener('change', () => {
      const player = state.players.find((p) => p.id === Number(checkbox.dataset.player));
      if (!player) return;
      setRoundBelote(player, Number(checkbox.dataset.roundIndex), checkbox.checked);
      render();
      persist();
    });
  });

  root.querySelectorAll('[data-belote-pending-toggle]').forEach((checkbox) => {
    checkbox.addEventListener('change', () => {
      const player = state.players.find((p) => p.id === Number(checkbox.dataset.player));
      if (!player) return;
      setPendingBelote(player, checkbox.checked);
      render();
    });
  });

  root.querySelectorAll('[data-action="remove-player"]').forEach((btn) => {
    btn.addEventListener('click', () => removePlayer(Number(btn.dataset.player)));
  });

  const addBtn = root.querySelector('[data-action="add-player"]');
  if (addBtn) addBtn.addEventListener('click', () => { addPlayer(); render(); persist(); });

  const endBtn = root.querySelector('[data-action="end-round"]');
  if (endBtn) endBtn.addEventListener('click', endRound);

  const newGameBtn = root.querySelector('[data-action="new-game"]');
  if (newGameBtn) newGameBtn.addEventListener('click', startNewGame);

  const canvas = document.getElementById('sparkle-canvas');
  if (canvas) startSparkles(canvas);
}

function togglePlusHint(input, value) {
  const hint = input.parentElement.querySelector('.plus-hint');
  if (hint) hint.style.display = value === '' ? '' : 'none';
}

function patchTotal(playerId) {
  const player = state.players.find((p) => p.id === playerId);
  const el = document.getElementById(`total-${playerId}`);
  if (player && el) el.textContent = playerTotal(player);
}

// --- Sparkles (ported from Sparkles.kt) ----------------------------------------------------

let sparkleRaf = null;

function startSparkles(canvas) {
  if (sparkleRaf) cancelAnimationFrame(sparkleRaf);
  const ctx = canvas.getContext('2d');
  const dpr = window.devicePixelRatio || 1;

  function resize() {
    canvas.width = window.innerWidth * dpr;
    canvas.height = window.innerHeight * dpr;
    canvas.style.width = `${window.innerWidth}px`;
    canvas.style.height = `${window.innerHeight}px`;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }
  resize();
  window.addEventListener('resize', resize);

  let seed = 42;
  function rand() {
    seed = (seed * 9301 + 49297) % 233280;
    return seed / 233280;
  }
  const particles = Array.from({ length: 42 }, () => ({
    x: rand(),
    y0: rand(),
    size: 4 + rand() * 7,
    colorIndex: Math.floor(rand() * ROUND_COLORS.length),
    fallSpeed: 0.25 + rand() * 0.5,
    twinklePhase: rand(),
  }));

  const durationMs = 9000;
  const start = performance.now();

  function drawSparkle(cx, cy, outerRadius, color, alpha) {
    const innerRadius = outerRadius * 0.35;
    const points = 4;
    const step = Math.PI / points;
    ctx.beginPath();
    for (let i = 0; i < points * 2; i++) {
      const radius = i % 2 === 0 ? outerRadius : innerRadius;
      const angle = i * step;
      const x = cx + radius * Math.cos(angle);
      const y = cy + radius * Math.sin(angle);
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
    ctx.closePath();
    ctx.globalAlpha = alpha;
    ctx.fillStyle = color;
    ctx.fill();
  }

  function frame(now) {
    if (!document.getElementById('sparkle-canvas')) {
      window.removeEventListener('resize', resize);
      return;
    }
    const time = ((now - start) % durationMs) / durationMs;
    const w = window.innerWidth;
    const h = window.innerHeight;
    ctx.clearRect(0, 0, w, h);
    particles.forEach((p) => {
      const fallen = (p.y0 + time * p.fallSpeed) % 1;
      const cx = p.x * w;
      const cy = fallen * h;
      const twinkle = 0.25 + 0.75 * Math.abs(Math.sin((time + p.twinklePhase) * 2 * Math.PI));
      drawSparkle(cx, cy, p.size, ROUND_COLORS[p.colorIndex], twinkle);
    });
    ctx.globalAlpha = 1;
    sparkleRaf = requestAnimationFrame(frame);
  }
  sparkleRaf = requestAnimationFrame(frame);
}

// ---------------------------------------------------------------------------------------------
// PWA install prompt + service worker
// ---------------------------------------------------------------------------------------------

const INSTALL_BANNER_DISMISSED_KEY = 'basicCardScore.installBannerDismissed';

function isInstallBannerDismissed() {
  try {
    return window.localStorage.getItem(INSTALL_BANNER_DISMISSED_KEY) === '1';
  } catch (err) {
    return false; // private browsing / storage disabled — banner may reappear, acceptable.
  }
}

function setInstallBannerDismissed() {
  try {
    window.localStorage.setItem(INSTALL_BANNER_DISMISSED_KEY, '1');
  } catch (err) {
    // ignore — nothing we can do if storage is unavailable.
  }
}

function isStandaloneDisplay() {
  return (
    (typeof window.matchMedia === 'function' && window.matchMedia('(display-mode: standalone)').matches) ||
    window.navigator.standalone === true // legacy iOS Safari flag
  );
}

function isIosDevice() {
  return /iphone|ipad|ipod/.test(window.navigator.userAgent.toLowerCase());
}

function setInstallBannerSpace(px) {
  document.documentElement.style.setProperty('--install-banner-space', `${px}px`);
}

function hideInstallBanner(banner) {
  banner.remove();
  setInstallBannerSpace(0);
}

let deferredInstallPrompt = null;
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
  showInstallBanner('prompt');
});

// Safari never fires beforeinstallprompt — show a translated "Share → Add to Home Screen" hint
// instead, once the page has loaded, under the same dismissed/already-installed guards.
if (isIosDevice()) {
  window.addEventListener('load', () => showInstallBanner('ios-hint'));
}

function showInstallBanner(mode) {
  if (isStandaloneDisplay() || isInstallBannerDismissed()) return;
  if (document.getElementById('install-banner')) return;

  const banner = document.createElement('div');
  banner.className = 'install-banner';
  banner.id = 'install-banner';
  const actionHtml =
    mode === 'prompt'
      ? `<button id="install-accept">${t('install_banner_action')}</button>`
      : `<span class="install-banner-hint">${t('install_banner_ios_hint')}</span>`;
  banner.innerHTML = `
    <span>${t('install_banner_text')}</span>
    ${actionHtml}
    <button class="dismiss" id="install-dismiss" aria-label="${t('license_dialog_close')}">${ICONS.close}</button>`;
  document.body.appendChild(banner);
  setInstallBannerSpace(banner.offsetHeight + 16);

  if (mode === 'prompt') {
    document.getElementById('install-accept').addEventListener('click', async () => {
      hideInstallBanner(banner);
      if (deferredInstallPrompt) {
        deferredInstallPrompt.prompt();
        await deferredInstallPrompt.userChoice;
        deferredInstallPrompt = null;
      }
    });
  }
  document.getElementById('install-dismiss').addEventListener('click', () => {
    setInstallBannerDismissed();
    hideInstallBanner(banner);
  });
}

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('service-worker.js').catch(() => {});
  });
}

// ---------------------------------------------------------------------------------------------
// Boot
// ---------------------------------------------------------------------------------------------

document.title = t('app_name');
loadInitialState();
render();
persist();
