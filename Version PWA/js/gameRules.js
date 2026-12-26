// Pure game-rules model, ported from the Android app's GameRules.kt — kept dependency-free so
// it can be read on its own, same spirit as the Kotlin RulesEngine (see CLAUDE.md).

window.GAME_CATALOG = [
  {
    id: 'flip7',
    displayName: 'Flip 7',
    category: 'score_race',
    winDirection: 'highest',
    endCondition: 'target',
    defaultTarget: 200,
    defaultRounds: 0,
    allowNegativeScores: false,
    teamsMode: false,
    autoComputeSecondScore: false,
    hasBeloteBonus: false,
  },
  {
    id: 'uno',
    displayName: 'Uno',
    category: 'score_race',
    winDirection: 'highest',
    endCondition: 'target',
    defaultTarget: 500,
    defaultRounds: 0,
    allowNegativeScores: false,
    teamsMode: false,
    autoComputeSecondScore: false,
    hasBeloteBonus: false,
  },
  {
    id: 'skyjo',
    displayName: 'Skyjo',
    category: 'low_score',
    winDirection: 'lowest',
    endCondition: 'target',
    defaultTarget: 100,
    defaultRounds: 0,
    allowNegativeScores: true,
    teamsMode: false,
    autoComputeSecondScore: false,
    hasBeloteBonus: false,
  },
  {
    id: 'six_qui_prend',
    displayName: '6 qui prend',
    category: 'low_score',
    winDirection: 'lowest',
    endCondition: 'target',
    defaultTarget: 66,
    defaultRounds: 0,
    allowNegativeScores: false,
    teamsMode: false,
    autoComputeSecondScore: false,
    hasBeloteBonus: false,
  },
  {
    id: 'papayoo',
    displayName: 'Papayoo',
    category: 'low_score',
    winDirection: 'lowest',
    endCondition: 'fixed_rounds',
    defaultTarget: 0,
    // 0 means "as many rounds as there are players" — see syncDynamicRoundsTarget in app.js.
    defaultRounds: 0,
    allowNegativeScores: false,
    teamsMode: false,
    autoComputeSecondScore: false,
    hasBeloteBonus: false,
  },
  {
    id: 'skull_king',
    displayName: 'Skull King',
    category: 'tricks_and_bids',
    winDirection: 'highest',
    endCondition: 'fixed_rounds',
    defaultTarget: 0,
    defaultRounds: 10,
    allowNegativeScores: true,
    teamsMode: false,
    autoComputeSecondScore: false,
    hasBeloteBonus: false,
  },
  {
    id: 'belote',
    displayName: 'Belote',
    category: 'teams',
    winDirection: 'highest',
    endCondition: 'target',
    defaultTarget: 1000,
    defaultRounds: 0,
    allowNegativeScores: false,
    teamsMode: true,
    autoComputeSecondScore: true,
    hasBeloteBonus: true,
  },
];

window.CATEGORY_ORDER = ['score_race', 'low_score', 'tricks_and_bids', 'teams'];

window.gameById = function gameById(id) {
  return window.GAME_CATALOG.find((g) => g.id === id) || null;
};

// Mirrors RulesEngine.kt exactly: TARGET ends the round in which any total reaches or passes
// targetValue (whichever direction the game plays), FIXED_ROUNDS ends once enough rounds have
// been played — the winner is always the best total for the game's own direction, decided
// separately by winnerIndices, never by whoever crossed the threshold first.
window.RulesEngine = {
  isGameOver(game, totals, roundsPlayed, targetValue) {
    if (targetValue <= 0) return false;
    if (game.endCondition === 'target') {
      return totals.some((t) => t >= targetValue);
    }
    return roundsPlayed >= targetValue;
  },

  winnerIndices(game, totals, roundsPlayed, targetValue) {
    if (totals.length === 0) return [];
    if (!window.RulesEngine.isGameOver(game, totals, roundsPlayed, targetValue)) return [];
    const best = game.winDirection === 'highest' ? Math.max(...totals) : Math.min(...totals);
    const indices = [];
    totals.forEach((t, i) => {
      if (t === best) indices.push(i);
    });
    return indices;
  },
};
