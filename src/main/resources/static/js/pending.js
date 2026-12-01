/**
 * 현재 탭의 현재 감상실에만 보관하는 기록입니다.
 * - chills: 로그인 전 소름. 로그인하면 회원 기록에 추가합니다.
 * - unsaved: 로그인한 회원이 남겼지만 저장하지 못한 소름. 같은 회원으로만 다시 저장합니다.
 * - drafts: 로그인이 풀려 저장하지 못한 감상의 글. 같은 회원이 다시 로그인하면 되돌립니다.
 * - login: 이 탭에서 로그인을 시작했다는 표시와, 로그인 뒤 이어갈 동작입니다.
 */
const KEY = 'solum.pending';
const empty = trackId => ({ trackId, chills: [], unsaved: [], drafts: null, login: null });
let state = empty(null);

const save = () => sessionStorage.setItem(KEY, JSON.stringify(state));
const byPosition = (a, b) => a.positionMs - b.positionMs || a.markedAt.localeCompare(b.markedAt);

export const leave = () => sessionStorage.removeItem(KEY);

function read() {
  try {
    const value = JSON.parse(sessionStorage.getItem(KEY));
    return value && Array.isArray(value.chills) ? { ...empty(value.trackId), ...value } : null;
  } catch {
    return null;
  }
}

/** 새로고침했거나 로그인 화면을 다녀온 같은 감상실이면 이어서 쓰고, 아니면 버립니다. */
export function open(trackId) {
  const stored = read();
  const reloaded = performance.getEntriesByType('navigation')[0]?.type === 'reload';
  state = stored && stored.trackId === trackId && (reloaded || stored.login) ? stored : empty(trackId);
  const login = state.login;
  state.login = null;
  save();
  return login;
}

export const all = () => [...state.chills].sort(byPosition);

export function add(chill) {
  state.chills.push(chill);
  save();
}

export function remove(keys) {
  state.chills = state.chills.filter(c => !keys.includes(c.key));
  save();
}

export function beginLogin(resume) {
  state.login = resume;
  save();
}

export const isLoggingIn = () => state.login !== null;

export const unsaved = memberId => state.unsaved.filter(c => c.memberId === memberId).sort(byPosition);

export function addUnsaved(chill, memberId) {
  state.unsaved.push({ ...chill, memberId });
  save();
}

export function removeUnsaved(keys) {
  state.unsaved = state.unsaved.filter(c => !keys.includes(c.key));
  save();
}

/** 다른 회원이 로그인했으면 이전 회원의 저장하지 못한 소름과 쓰던 글을 버립니다. */
export function keepOnly(memberId) {
  state.unsaved = state.unsaved.filter(c => c.memberId === memberId);
  if (state.drafts?.memberId !== memberId) state.drafts = null;
  save();
}

export function keepDrafts(memberId, drafts, edits) {
  state.drafts = drafts.length || edits.length ? { memberId, drafts, edits } : null;
  save();
}

/** 같은 회원이면 보관한 글을 꺼내고 지웁니다. */
export function takeDrafts(memberId) {
  const kept = state.drafts?.memberId === memberId ? state.drafts : null;
  if (kept) {
    state.drafts = null;
    save();
  }
  return kept;
}
