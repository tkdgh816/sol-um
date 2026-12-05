import { api, currentMember, el, goLogin, logout, showAccount, toast, tokens } from './api.js';
import { DELETE_CHILL_CONFIRM, ELEMENTS, REASONS, SENTIMENTS, elementDot, pointChip, time, toSecond, tone } from './labels.js';
import * as pending from './pending.js';
import { coverTone } from './cover.js';
import { RoomPlayer } from './player.js';

const MARK_INTERVAL_MS = 500;
const MAX_CHARACTERS = 500;
const GONE = '더 이상 볼 수 없는 감상이에요';

const room = document.getElementById('room');
const trackId = Number(room.dataset.track);
const query = new URLSearchParams(location.search);
const sharedKey = /^[0-9a-f-]{36}$/.test(query.get('chill') ?? '') ? query.get('chill') : null;
const $ = id => document.getElementById(id);
const segmenter = new Intl.Segmenter('ko', { granularity: 'grapheme' });
const count = text => [...segmenter.segment(text.replace(/\r\n?/g, '\n').trim())].length;
const chip = point => pointChip(point);

let me = null;
/** 지도 필터. ''는 전체, 아니면 '감정:요소'입니다. */
let filter = '';
/** 타임라인의 전체 길이와, 그 길이를 구할 때 플레이어가 알려 준 곡 길이입니다. */
let duration = 1;
let playerDuration = 0;
let playhead = null;
/**
 * 감상을 보고 있는 곳. 봉우리나 구간 카드로 고르면 kind는 'segment', at은 구간의 대표 시점입니다.
 * 재생 막대나 지도의 빈 곳으로 고르면 kind는 'position', at은 그 위치이고 앞뒤 NEAR_MS의 감상을 봅니다.
 */
let focus = null;
/** 재생 막대를 끌고 있는 동안에는 재생 위치로 덮어쓰지 않습니다. */
let seeking = false;

const ICON_PLAY = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4 2.5v11l9-5.5z"/></svg>';
const ICON_PAUSE = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M3.5 2.5h3v11h-3zM9.5 2.5h3v11h-3z"/></svg>';
/** 공감 버튼의 하트입니다. 공감하지 않았으면 선만, 공감했으면 속을 채웁니다(app.css의 .agree). */
const ICON_HEART = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M8 13.5S2 9.8 2 5.8A3 3 0 0 1 8 4a3 3 0 0 1 6 1.8c0 4-6 7.7-6 7.7z"/></svg>';
/** 반복 버튼의 돌아가는 화살표입니다. 선으로 그립니다(app.css의 .loopicon). */
const ICON_LOOP = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M2.5 8a5.5 5.5 0 0 1 9.4-3.9L13.5 5.7M13.5 2v3.7H9.8M13.5 8a5.5 5.5 0 0 1-9.4 3.9L2.5 10.3M2.5 14v-3.7h3.7"/></svg>';
/** 지도 곡선의 바닥과 가장 높은 봉우리의 높이입니다. 그림 높이를 100으로 본 값입니다. */
const CURVE_BASE = 94;
const CURVE_TOP = 16;
let chills = [];
let selected = null;
let sharing = null;
let shared = null;
let map = { segments: [], dotSeconds: [] };
let openList = null;
/** 고른 대목의 감상 전체를 가운데 창으로 보고 있는지입니다. 구간은 openList가 있으면 보고 있는 것입니다. */
let reading = false;
/** 감상 카드에 먼저 보여 줄 대표 감상의 수입니다. 구간의 대표 감상은 서버가 같은 수로 줍니다. */
const SHOWN = 3;
let mapRequest = 0;
let lastMarkedAt = -Infinity;
/** 로그인 전 소름을 추가할지 답한 뒤 이어갈 동작입니다. 버리면 취소합니다. */
let afterOffer = null;
let reporting = null;
let recommended = null;
let flushing = false;
/** 재생을 시작할 위치. 로그인 전에 듣던 곳, 공유받은 소름, 내가 남긴 소름에서 고른 시점 순으로 정합니다. */
let startAt = /^\d{1,8}$/.test(query.get('t') ?? '') ? Number(query.get('t')) : null;
const drafts = new Map();
const editing = new Map();

// 듣는 곳의 바탕과 재생 막대 색을 앨범 커버에 맞춥니다. 못 읽으면 기본 색을 그대로 둡니다.
coverTone(room.dataset.video).then(tone => {
  if (!tone) return;
  const hero = room.querySelector('.hero');
  for (const [name, value] of Object.entries(tone)) hero.style.setProperty(name, value);
});

const player = new RoomPlayer({
  videoId: room.dataset.video,
  // 위치만 맞추고 재생은 사용자가 시작합니다.
  onReady: () => startAt !== null && player.moveTo(startAt),
  onChange: () => {
    $('chill').disabled = !player.canMark();
    $('unplayable').hidden = !player.failed;
    $('hint').hidden = player.failed;
    $('play').disabled = !player.ready || player.failed;
    renderPlay();
    $('hint').textContent = !player.ready || [-1, 5].includes(player.state)
      ? '곡을 재생하면 소름을 남길 수 있어요' : '기억하고 싶은 순간에 소름을 남겨 보세요';
    renderTimeline();
  },
  onMove: () => {},
  onError: () => {},
});

/** 반복 사이에 잠깐 멈춘 동안은 사용자가 멈춘 것이 아니므로 계속 재생 중으로 보여 줍니다. */
function renderPlay() {
  const playing = player.isPlaying() || loop?.phase === 'gap';
  $('play').innerHTML = playing ? ICON_PAUSE : ICON_PLAY;
  $('play').setAttribute('aria-label', playing ? '일시정지' : '재생');
}

/** 위치를 옮깁니다. 반복 범위 밖으로 옮기면 다른 곳을 듣겠다는 뜻이므로 반복을 끕니다. */
function moveTo(ms) {
  if (loop && (ms < loop.fromMs || ms > loop.toMs)) stopLoop();
  startAt = ms;
  player.moveTo(ms);
}

// ---------- 반복 듣기

/**
 * 기준 시점의 앞뒤 LOOP_HALF_MS를 반복합니다. 기준은 구간이면 가운데, 대목이면 고른 위치, 내 소름이면 그 위치입니다.
 * 구간은 서버(SegmentGrouper.WINDOW_MS)에서 4초 폭을 넘지 않게 묶으므로, 가운데의 앞뒤 4초에 구간 전체와 앞뒤 2초 이상이 들어갑니다.
 * 묶는 폭을 늘리면 이 값도 함께 봐야 합니다.
 */
const LOOP_HALF_MS = 4000;
/** 범위 끝에서 줄이고 처음에서 키우는 시간입니다. 길면 짧은 범위에서 정작 들으려던 대목이 작게 들립니다. */
const FADE_OUT_MS = 500;
const FADE_IN_MS = 500;
/** 한 번 돌고 다음 반복을 시작하기 전에 멈춰 두는 시간입니다. 귀가 ‘다시 처음’임을 알아채게 합니다. */
const LOOP_GAP_MS = 500;
/**
 * 반복 중인 범위. source는 켠 곳('segment' | 'position' | 'chill'), key는 그 대상(구간의 대표 시점, 고른 위치, 소름의 key)입니다.
 * volume은 사용자의 볼륨이고 페이드는 이 값까지만 키웁니다.
 * phase는 seek(처음에서 재생되기를 기다림) → in → play → out → gap(멈추고 처음으로 옮겨 둔 채 기다림) → seek를 돕니다.
 */
let loop = null;

const loopRange = centerMs => ({
  fromMs: Math.max(0, centerMs - LOOP_HALF_MS),
  toMs: playerDuration ? Math.min(playerDuration, centerMs + LOOP_HALF_MS) : centerMs + LOOP_HALF_MS,
});
const isLoop = (source, key) => loop?.source === source && loop.key === key;

function toggleLoop(source, key, centerMs) {
  if (isLoop(source, key)) {
    stopLoop();
    return;
  }
  if (!player.ready || player.failed) {
    toast('곡을 불러온 뒤에 반복할 수 있어요');
    return;
  }
  if (loop) stopLoop();
  loop = { ...loopRange(centerMs), source, key, volume: player.volume(), phase: 'seek', fadeAt: 0 };
  // 처음 시작할 때도 작게 시작해 키웁니다.
  player.setVolume(0);
  moveTo(loop.fromMs);
  if (!player.isPlaying()) player.play();
  syncLoop();
}

/** 반복을 끕니다. 페이드 중이었다면 볼륨을 사용자의 값으로 돌려놓습니다. 반복을 끄는 길은 모두 여기를 지납니다. */
function stopLoop() {
  if (!loop) return;
  if (loop.phase !== 'play') player.setVolume(loop.volume);
  // 반복 사이에 멈춰 있었다면 사용자가 멈춘 것이 아니므로 이어서 재생합니다.
  const gap = loop.phase === 'gap';
  loop = null;
  if (gap) player.play();
  renderPlay();
  syncLoop();
}

/**
 * 반복 버튼의 눌림과 반복 중 표시를 맞춥니다. 내 소름에서 감상을 쓰는 중일 수 있으므로 목록을 다시 그리지 않고 버튼만 바꿉니다.
 */
function syncLoop() {
  for (const button of document.querySelectorAll('.looptoggle')) {
    button.setAttribute('aria-pressed', String(button.dataset.loop === (loop && `${loop.source}:${loop.key}`)));
  }
  $('loopbar').hidden = !loop;
  $('loopbar').replaceChildren(...(loop ? [
    el('span', { class: 'loopicon', innerHTML: ICON_LOOP }),
    el('span', { class: 'mono' }, `${time(loop.fromMs)}–${time(loop.toMs)}`),
    el('span', {}, '반복 중'),
    el('button', { type: 'button', class: 'loopoff', 'aria-label': '반복 끄기', onclick: stopLoop }, '✕'),
  ] : []));
}

/** 반복 버튼입니다. text가 없으면 화살표만 보입니다. */
function loopToggle(source, key, centerMs, text) {
  const range = loopRange(centerMs);
  const label = `${time(range.fromMs)}–${time(range.toMs)} 반복`;
  return el('button', {
    type: 'button', class: 'looptoggle small', 'data-loop': `${source}:${key}`, 'aria-pressed': String(isLoop(source, key)),
    title: label, 'aria-label': label, onclick: () => toggleLoop(source, key, centerMs),
  }, el('span', { class: 'loopicon', innerHTML: ICON_LOOP }), text);
}

/**
 * 반복 범위 끝에 가까워지면 줄이고, 처음으로 옮긴 뒤 다시 재생되면 키웁니다.
 * 재생 위치를 넉넉히 넘거나 앞서면 YouTube 화면의 조작으로 옮긴 것이므로 반복을 끕니다.
 */
function loopTick() {
  if (!loop) return;
  if (loop.phase === 'gap') {
    if (performance.now() - loop.fadeAt >= LOOP_GAP_MS) {
      loop.phase = 'seek';
      player.play();
      renderPlay();
    }
    return;
  }
  const ended = player.isEnded();
  if (!player.isPlaying() && !ended) {
    // 페이드 중에 멈추면 소리를 돌려놓고, 다시 재생하면 그대로 이어 듣습니다.
    if (player.isPaused() && (loop.phase === 'in' || loop.phase === 'out')) {
      player.setVolume(loop.volume);
      loop.phase = 'play';
    }
    return;
  }
  if (loop.phase === 'seek') {
    if (player.target !== null || !player.isPlaying()) return;
    loop.phase = 'in';
    loop.fadeAt = performance.now();
  }
  const ms = player.positionMs();
  // 플레이어는 옮긴 곳에서 1.5초 안쪽에 자리 잡으면 다 옮긴 것으로 보므로, 그보다 넉넉히 둡니다.
  if (!ended && (ms < loop.fromMs - 2000 || ms > loop.toMs + 2000)) {
    stopLoop();
    return;
  }
  const now = performance.now();
  if (loop.phase === 'in') {
    const k = Math.min(1, (now - loop.fadeAt) / FADE_IN_MS);
    player.setVolume(loop.volume * k);
    if (k === 1) loop.phase = 'play';
  } else if (loop.phase === 'play') {
    // 반복 중에 사용자가 볼륨을 바꾸면 그 값을 따릅니다.
    if (!player.isMuted()) loop.volume = player.volume();
    if (ended || ms >= loop.toMs - FADE_OUT_MS) {
      loop.phase = 'out';
      loop.fadeAt = now;
    }
  }
  if (loop.phase === 'out') {
    const k = Math.min(1, (now - loop.fadeAt) / FADE_OUT_MS);
    player.setVolume(loop.volume * (1 - k));
    // 다 줄였으면 멈추고 처음으로 옮겨 둔 채 LOOP_GAP_MS를 기다립니다. 옮기는 동안의 버퍼링도 이 틈에 묻힙니다.
    if (k === 1 || ended || ms >= loop.toMs) {
      player.pause();
      player.moveTo(loop.fromMs);
      loop.phase = 'gap';
      loop.fadeAt = now;
    }
  }
}
// 0.25초마다 도는 tick으로는 페이드가 거칠어서 따로 촘촘하게 봅니다.
setInterval(loopTick, 50);

/** 내 소름은 듣는 곳의 버튼으로 펴고 접습니다. */
function openMine(open) {
  $('mine-section').hidden = !open;
  $('mine-toggle').setAttribute('aria-expanded', String(open));
}
$('mine-toggle').addEventListener('click', () => openMine($('mine-section').hidden));
$('mine-close').addEventListener('click', () => {
  openMine(false);
  $('mine-toggle').focus();
});

function showMine() {
  openMine(true);
  $('mine-section').scrollIntoView({ block: 'nearest' });
}

$('play').innerHTML = ICON_PLAY;
$('play').addEventListener('click', () => {
  // 반복 사이에 멈춘 동안 누르면 일시정지로 봅니다. 다시 누르면 반복의 처음부터 작게 시작해 키웁니다.
  if (loop?.phase === 'gap') {
    loop.phase = 'seek';
    renderPlay();
  } else {
    player.toggle();
  }
});
$('seek').addEventListener('input', () => { seeking = true; });
$('seek').addEventListener('change', () => {
  seeking = false;
  if (playerDuration) listenFrom(Math.floor($('seek').value / 1000 * playerDuration));
});

/** R은 반복 중이면 끄고, 아니면 감상을 보고 있는 구간이나 대목을 반복합니다. */
function loopFocus() {
  if (loop) {
    stopLoop();
  } else if (focus?.kind === 'position') {
    toggleLoop('position', focus.at, focus.at);
  } else if (focus?.kind === 'segment') {
    const s = map.segments.find(x => x.startMs === focus.at);
    if (s) toggleLoop('segment', s.startMs, (s.startMs + s.endMs) / 2);
  }
}

// 소름은 S로 남기고, 스페이스는 다른 플레이어처럼 재생과 정지를 맡깁니다. R은 반복을 켜고 끕니다.
// S는 한글 입력 상태에서도 같은 자리의 키로 알아보도록 e.code로 봅니다. 글을 쓰는 중에는 둘 다 쓰지 않습니다.
// 버튼이나 링크에 포커스가 있으면 스페이스는 그 버튼을 누르는 브라우저 동작으로 둡니다.
addEventListener('keydown', e => {
  if (e.repeat || e.ctrlKey || e.metaKey || e.altKey) return;
  if (e.target.closest?.('input, textarea, select, dialog, [contenteditable]')) return;
  if (e.code === 'KeyS') {
    e.preventDefault();
    $('chill').click();
  } else if (e.code === 'KeyR') {
    e.preventDefault();
    loopFocus();
  } else if (e.code === 'Space' && !e.target.closest?.('button, a')) {
    e.preventDefault();
    $('play').click();
  }
});

// ---------- 회원

const isWriting = () => [...drafts.values()].some(d => d.body.trim()) || editing.size > 0;

/** 로그인이 풀렸습니다. 쓰던 글은 같은 회원이 다시 로그인할 때까지 감춰 둡니다. */
function signedOut() {
  if (me) {
    pending.keepDrafts(me.id,
      [...drafts].filter(([, d]) => d.body.trim()).map(([key, d]) => ({ key, ...d })),
      [...editing].map(([id, e]) => ({ id, ...e })));
  }
  me = null;
  chills = [];
  drafts.clear();
  editing.clear();
  recommended = null;
  afterOffer = null;
  $('offer').hidden = true;
  renderAccount();
  renderMine();
  renderMap();
}

async function refreshMember() {
  const found = await currentMember();
  if (found?.id !== me?.id) {
    drafts.clear();
    editing.clear();
  }
  me = found;
  chills = me ? await api('GET', `/api/tracks/${trackId}/chills`, undefined, me.id) : [];
  if (me) {
    // 다른 회원의 저장하지 못한 소름과 쓰던 글은 버리고, 같은 회원의 글은 되돌립니다.
    pending.keepOnly(me.id);
    const kept = pending.takeDrafts(me.id);
    kept?.drafts.forEach(({ key, ...draft }) => drafts.set(key, draft));
    kept?.edits.forEach(({ id, ...edit }) => editing.set(id, edit));
    if (kept) selected = kept.drafts[0]?.key ?? chills.find(c => c.impression && editing.has(c.impression.id))?.key ?? selected;
  }
  renderAccount();
  renderMine();
  if (me) flushUnsaved();
}

/** 다른 탭에서 로그인하거나 로그아웃했을 때 이 탭의 화면을 맞춥니다. */
async function syncMember() {
  const before = me?.id;
  try {
    if (tokens.read()) await refreshMember();
    else if (me) signedOut();
  } catch {
    return;
  }
  if (me?.id !== before) {
    loadMap();
    if (sharedKey) loadShared();
  }
  offerPending();
}
addEventListener('storage', e => e.key === 'solum.auth' && syncMember());

/** 이 탭에서 로그인하지 않았는데 로그인되어 있다면, 로그인 전 소름을 내 기록에 추가할지 묻습니다. 재생은 막지 않습니다. */
function offerPending() {
  $('offer').hidden = !(me && pending.all().length);
  if ($('offer').hidden) afterOffer = null;
}

$('offer-add').addEventListener('click', async () => {
  try {
    await addPending();
  } catch (e) {
    toast(e.message);
    return;
  }
  if (afterOffer?.key && chills.some(c => c.key === afterOffer.key)) selected = afterOffer.key;
  if (afterOffer?.share && chills.some(c => c.key === afterOffer.share)) sharing = afterOffer.share;
  const resumed = afterOffer;
  offerPending();
  renderMine();
  if (resumed) showMine();
});
$('offer-drop').addEventListener('click', () => {
  pending.remove(pending.all().map(c => c.key));
  offerPending();
  renderMine();
});
// 닫아도 로그인 전 소름은 남습니다. 그 소름을 쓰려 하거나 새로고침하면 다시 묻습니다.
$('offer-close').addEventListener('click', () => {
  afterOffer = null;
  $('offer').hidden = true;
});

/** 저장하지 못한 소름을 같은 회원의 기록으로 다시 저장합니다. */
async function flushUnsaved() {
  if (flushing || !me) return;
  const items = pending.unsaved(me.id).slice(0, 500);
  if (!items.length) return;
  flushing = true;
  try {
    chills = await api('POST', `/api/tracks/${trackId}/chills`, { chills: items.map(({ memberId, ...chill }) => chill) }, me.id);
    pending.removeUnsaved(items.map(c => c.key));
    renderMine();
    toast('저장하지 못했던 소름을 저장했어요');
  } catch (e) {
    if (e.status === 401) signedOut();
    else if (e.code === 'MEMBER_CHANGED') await syncMember();
  } finally {
    flushing = false;
  }
}
addEventListener('online', flushUnsaved);
setInterval(flushUnsaved, 5000);

function renderAccount() {
  showAccount(me, () => requireMember({}), async () => {
    await logout();
    location.reload();
  });
}

/** 로그인되어 있으면 true. 아니면 듣던 위치와 필터, 하려던 동작을 기억하고 이 탭에서 로그인을 시작합니다. */
async function requireMember(resume) {
  if (me) return true;
  try {
    if (await currentMember()) {
      // 다른 탭에서 로그인했습니다. 로그인 전 소름에 하려던 동작은 추가할지 답한 뒤에 이어갑니다.
      await syncMember();
      if (resume.key || resume.share) afterOffer = resume;
      else toast('다른 탭에서 로그인했어요. 다시 눌러 주세요');
      return false;
    }
  } catch (e) {
    toast(e.message);
    return false;
  }
  const positionMs = player.ready && !player.failed ? player.positionMs() : startAt;
  pending.beginLogin({ ...resume, positionMs, filter });
  goLogin();
  return false;
}

// 로그인하지 않고 ‘내가 남긴 소름’을 누르면 감상실을 떠나기 전에 로그인을 요청합니다. 로그인 전 소름은 로그인한 뒤 기록에 추가하고 이동합니다.
const mineLink = document.querySelector('.menu a[href$="/me/chills"]');
mineLink?.addEventListener('click', async e => {
  if (me || e.button || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
  e.preventDefault();
  // 다른 탭에서 로그인했고 추가할지 물을 소름이 없으면 바로 이동합니다.
  if (await requireMember({ mine: true }) || (me && !pending.all().length)) location.assign(mineLink.href);
});

/** 회원 기록을 바꾸는 요청. 로그인이 풀렸거나 회원이 바뀌었으면 화면을 맞춥니다. */
async function change(method, path, body) {
  try {
    return { ok: true, data: await api(method, path, body, me?.id) };
  } catch (e) {
    if (e.status === 401) {
      const writing = isWriting();
      signedOut();
      toast(writing ? '로그인이 풀렸어요. 다시 로그인하면 쓰던 글을 이어서 쓸 수 있어요' : '로그인이 풀렸어요. 다시 로그인해 주세요');
    } else if (e.code === 'MEMBER_CHANGED') {
      await refreshMember().catch(() => signedOut());
      toast(e.message);
    } else {
      toast(e.message);
    }
    return { ok: false, error: e };
  }
}

// ---------- 소름 남기기

$('chill').addEventListener('click', async () => {
  const now = performance.now();
  if (!player.canMark() || now - lastMarkedAt < MARK_INTERVAL_MS) return;
  lastMarkedAt = now;
  // 재생 시점은 초 단위로 내립니다. 같은 초에 내 소름이 있으면 새로 남기지 않고, 재생은 그대로 둡니다.
  const positionMs = toSecond(player.positionMs());
  if (ownChills().some(c => c.positionMs === positionMs)) {
    toast(`${time(positionMs)}에 남긴 소름이 있어요`);
    return;
  }
  const chill = { key: crypto.randomUUID(), positionMs, markedAt: new Date().toISOString() };
  // 다른 탭에서 로그인했다면 새 소름은 바로 회원 기록이 됩니다.
  if (!me && tokens.read()) await syncMember();
  if (!me) {
    pending.add(chill);
    marked(chill);
    return;
  }
  // 응답을 기다리는 사이 다른 탭에서 회원이 바뀔 수 있으므로, 누른 시점의 회원으로 끝까지 처리합니다.
  const memberId = me.id;
  try {
    const saved = await api('POST', `/api/tracks/${trackId}/chills`, { chills: [chill] }, memberId);
    if (me?.id !== memberId) return;
    chills = saved;
    marked(chill);
  } catch (e) {
    if (e.status === 401 || e.code === 'MEMBER_CHANGED') {
      pending.add(chill);
      if (e.status !== 401) await refreshMember().catch(() => signedOut());
      else if (me?.id === memberId) signedOut();
      renderMine();
      toast(e.status === 401 ? '로그인이 풀렸어요. 다시 로그인하면 이 소름을 기록에 추가할게요'
        : '다른 회원으로 로그인되어 있어요. 이 소름은 이 탭에만 남아 있어요');
    } else if (e.status === 0 || e.status >= 500) {
      pending.addUnsaved(chill, memberId);
      renderMine();
      toast('아직 저장하지 못했어요. 연결되면 다시 저장할게요');
    } else {
      toast('소름을 저장하지 못했어요. 다시 남겨 주세요');
    }
  }
});

function marked(chill) {
  renderMine();
  toast(`${time(chill.positionMs)}에 소름을 남겼어요. 포인트를 고르면 소름 지도에 함께 표시돼요`);
}

// ---------- 내 소름

/** 이 감상실에서 내가 남긴 소름 전부입니다. 저장된 소름, 저장하지 못한 소름, 로그인 전 소름을 재생순으로 모읍니다. */
function ownChills() {
  const before = pending.all().map(c => ({ ...c, before: true }));
  const unsaved = me ? pending.unsaved(me.id).map(c => ({ ...c, unsaved: true })) : [];
  return [...chills, ...unsaved, ...before]
    .sort((a, b) => a.positionMs - b.positionMs || a.markedAt.localeCompare(b.markedAt) || (a.id ?? 0) - (b.id ?? 0));
}

function renderMine() {
  const items = ownChills();
  $('mine').replaceChildren(...(items.length ? items.map(chillCard) : [el('p', { class: 'empty' }, '아직 남긴 소름이 없어요')]));
  $('mine-count').textContent = items.length;
  $('mine-count').hidden = !items.length;
  renderTimeline();
}

function chillCard(chill) {
  const listen = el('button', {
    type: 'button', class: 'time', onclick: () => listenFrom(chill.positionMs), 'aria-label': `${time(chill.positionMs)}부터 듣기`,
  }, time(chill.positionMs));
  // 감상을 쓰는 동안 손을 입력칸에 둔 채 그 대목을 계속 들을 수 있게 합니다.
  const repeat = loopToggle('chill', chill.key, chill.positionMs);
  const remove = el('button', { type: 'button', class: 'plain small', onclick: () => removeChill(chill) }, '삭제');
  if (chill.unsaved) {
    return el('article', { class: 'card' }, el('div', { class: 'line' },
      listen, repeat, el('span', { class: 'badge warn' }, '저장 대기'), el('span', { class: 'soft grow' }, '아직 저장하지 못했어요'), remove));
  }
  const isOpen = selected === chill.key && !chill.before;
  return el('article', { class: isOpen ? 'card open' : 'card' },
    el('div', { class: 'line' },
      listen,
      repeat,
      chill.before && el('span', { class: 'badge' }, '로그인 전'),
      el('span', { class: 'grow' }),
      el('button', { type: 'button', class: 'small', 'aria-expanded': String(isOpen), onclick: () => select(chill) },
        isOpen ? '닫기' : chill.before || !chill.points.length ? '포인트 고르기' : '포인트와 감상'),
      el('button', { type: 'button', class: 'plain small', onclick: () => share(chill) }, '소름 공유'),
      remove),
    // 포인트는 버튼 줄과 나눠 아랫줄에 가로로 둡니다. 좁은 화면에서 버튼 사이에 끼면 칩이 세로로 찌그러집니다.
    // 펼치면 아래 포인트 고르기에 같은 포인트가 표시되므로 뺍니다.
    !isOpen && chill.points?.length > 0 && el('div', { class: 'chips minechips' }, chill.points.map(chip)),
    sharing === chill.key && !chill.before && shareBox(chill),
    isOpen && editor(chill));
}

/** 로그인 전 소름은 로그인해 내 기록에 추가한 뒤에 다룰 수 있습니다. */
async function ownChill(chill, resume) {
  if (!chill.before) return true;
  if (me) {
    afterOffer = resume;
    $('offer').hidden = false;
    $('offer').scrollIntoView({ block: 'nearest' });
    toast('먼저 로그인 전 소름을 내 기록에 추가할지 정해 주세요');
  } else {
    await requireMember(resume);
  }
  return false;
}

async function select(chill) {
  if (!await ownChill(chill, { key: chill.key })) return;
  selected = selected === chill.key ? null : chill.key;
  renderMine();
}

async function share(chill) {
  if (!await ownChill(chill, { share: chill.key })) return;
  sharing = sharing === chill.key ? null : chill.key;
  renderMine();
}

function shareBox(chill) {
  const link = `${location.origin}/tracks/${trackId}?chill=${chill.key}`;
  const input = el('input', { readOnly: true, value: link, 'aria-label': '소름 링크', onfocus: e => e.target.select() });
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(link);
      toast('소름 링크를 복사했어요');
    } catch {
      input.focus();
      toast('링크를 직접 복사해 주세요');
    }
  };
  return el('div', { class: 'share' }, input, el('button', { type: 'button', onclick: copy }, '복사'));
}

async function removeChill(chill) {
  if (chill.unsaved) {
    pending.removeUnsaved([chill.key]);
  } else if (chill.before) {
    pending.remove([chill.key]);
    offerPending();
  } else {
    const filled = chill.points.length || chill.impression;
    if (filled && !confirm(DELETE_CHILL_CONFIRM)) return;
    const result = await change('DELETE', `/api/chills/${chill.id}`);
    if (!result.ok && result.error.status !== 404) return;
    chills = chills.filter(c => c.key !== chill.key);
    drafts.delete(chill.key);
    if (filled) loadMap();
    if (chill.key === sharedKey) loadShared();
  }
  renderMine();
}

function updated(chill) {
  chills = chills.map(c => c.id === chill.id ? chill : c);
  renderMine();
  loadMap();
  if (chill.key === sharedKey) loadShared();
}

async function apply(method, path, body) {
  const result = await change(method, path, body);
  if (result.ok) updated(result.data);
  return result;
}

/** 포인트를 지울 수 없는 이유입니다. 지울 수 있으면 빈 문자열입니다. 추가는 언제나 됩니다. */
function pointLock(chill) {
  if (!chill.impression) return '';
  if (chill.impression.agreements > 0) return '공감을 받은 감상이 있는 소름의 포인트는 지울 수 없어요';
  return chill.points.length === 1 ? '감상이 있는 소름에는 포인트가 하나 이상 있어야 해요' : '';
}

function editor(chill) {
  const lock = pointLock(chill);
  const groups = Object.entries(SENTIMENTS).map(([sentiment, name]) => el('div', { class: `pointrow ${tone(sentiment)}` },
    el('strong', {}, name),
    el('div', { class: 'points' }, Object.entries(ELEMENTS).map(([element, text]) => {
      const point = chill.points.find(p => p.sentiment === sentiment && p.element === element);
      return el('button', {
        type: 'button', class: 'chip', 'aria-pressed': String(!!point), disabled: !!point && !!lock,
        title: point ? lock : '',
        // 포인트는 누르는 즉시 저장됩니다. 저장 버튼이 없으므로 결과를 알려 줍니다.
        onclick: async () => {
          const result = point ? await apply('DELETE', `/api/chills/${chill.id}/points/${point.id}`)
            : await apply('POST', `/api/chills/${chill.id}/points`, { points: [{ sentiment, element }] });
          if (result.ok) toast(point ? '포인트를 지웠어요' : '포인트를 남겼어요. 소름 지도에 표시돼요');
        },
      }, text);
    }))));
  return el('div', { class: 'editor' }, groups,
    chill.impression ? ownImpression(chill, chill.impression) : chill.points.length > 0 && writeForm(chill));
}

function textBox(value, onInput) {
  const counter = el('small', {});
  const submit = el('button', { class: 'primary' });
  const area = el('textarea', { value, 'aria-label': '감상' });
  const update = () => {
    const n = count(area.value);
    counter.textContent = `${n} / ${MAX_CHARACTERS}`;
    submit.disabled = n === 0 || n > MAX_CHARACTERS;
  };
  area.addEventListener('input', () => { onInput(area.value); update(); });
  update();
  return { area, counter, submit };
}

function writeForm(chill) {
  const draft = drafts.get(chill.key) ?? { body: '' };
  drafts.set(chill.key, draft);
  const box = textBox(draft.body, v => { draft.body = v; });
  box.submit.textContent = '감상 남기기';
  return el('form', {
    class: 'write',
    onsubmit: async e => {
      e.preventDefault();
      box.submit.disabled = true;
      const result = await change('POST', `/api/chills/${chill.id}/impressions`, { body: draft.body });
      box.submit.disabled = false;
      if (!result.ok) return;
      drafts.delete(chill.key);
      updated(result.data);
    },
  },
  el('strong', {}, '감상 쓰기 ', el('span', { class: 'badge' }, '선택')),
  el('p', { class: 'soft small' }, '포인트는 이미 저장됐어요. 이 순간에 무엇을 듣고 어떻게 느꼈는지 한 편으로 적어 주세요'),
  box.area, el('div', { class: 'line actions' }, box.counter, box.submit));
}

function ownImpression(chill, impression) {
  const chips = chill.points.map(chip);
  const edit = editing.get(impression.id);
  if (!edit) {
    return el('div', { class: 'card' }, chips, el('p', { class: 'body' }, impression.body), el('div', { class: 'line' },
      impression.hidden ? el('small', { class: 'danger' }, '운영자가 숨긴 감상이에요. 삭제만 할 수 있어요')
        : impression.agreements > 0
        ? el('small', { title: '공감을 받은 감상은 수정할 수 없어요' }, `공감 ${impression.agreements}`)
        : el('button', { type: 'button', class: 'plain', onclick: () => { editing.set(impression.id, { body: impression.body, version: impression.version }); renderMine(); } }, '수정'),
      el('button', {
        type: 'button', class: 'plain', onclick: () => confirm('감상을 삭제하면 받은 공감도 함께 삭제돼요')
          && apply('DELETE', `/api/impressions/${impression.id}`),
      }, '삭제')));
  }
  const box = textBox(edit.body, v => { edit.body = v; });
  box.submit.textContent = '저장';
  const stop = () => { editing.delete(impression.id); renderMine(); };
  return el('form', {
    class: 'card',
    onsubmit: async e => {
      e.preventDefault();
      const result = await change('PATCH', `/api/impressions/${impression.id}`, { body: edit.body, version: edit.version });
      if (result.ok) {
        editing.delete(impression.id);
        updated(result.data);
      } else if (result.error.code === 'IMPRESSION_CHANGED' || result.error.code === 'RULE') {
        // 다른 곳에서 고쳤거나 그사이 공감을 받았습니다. 지금 상태를 다시 보여 줍니다.
        if (result.error.code === 'IMPRESSION_CHANGED') editing.delete(impression.id);
        const message = result.error.message;
        await refreshMember().catch(() => {});
        toast(message);
      }
    },
  }, chips, box.area, el('div', { class: 'line actions' }, box.counter, el('button', { type: 'button', class: 'plain', onclick: stop }, '취소'), box.submit));
}

// ---------- 공감

/** agreed가 true면 공감을, false면 취소를 요청합니다. 읽은 글의 버전을 함께 보내 수정된 글에는 공감하지 않습니다. */
async function agree(impression, agreed) {
  const path = `/api/impressions/${impression.id}/agreement`;
  const result = agreed ? await change('PUT', path, { version: impression.version }) : await change('DELETE', path);
  if (!result.ok && result.error.status === 404) toast(GONE);
  if (!result.ok && !me) return;
  loadMap();
  if (sharedKey) loadShared();
  if (me) {
    chills = await api('GET', `/api/tracks/${trackId}/chills`, undefined, me.id).catch(() => chills);
    renderMine();
  }
}

async function toggleAgreement(impression) {
  if (!await requireMember({ agree: { id: impression.id, version: impression.version } })) return;
  await agree(impression, !impression.agreed);
}

/** 감상은 소름의 포인트 전체에 관한 글입니다. 지도 필터에 맞는 포인트를 강조해 어떤 포인트로 걸렸는지 보여 줍니다. */
function filterChip(point) {
  const node = chip(point);
  if (filter === `${point.sentiment}:${point.element}`) node.classList.add('match');
  return node;
}

function impressionList(items) {
  if (!items.length) return el('p', { class: 'empty' }, '아직 남겨진 감상이 없어요');
  // 윗줄은 어떤 포인트로, 누가, 언제 남긴 감상인지 알려 주고, 아랫줄에는 할 수 있는 동작만 둡니다.
  return items.map(i => el('div', { class: 'impression' },
    el('div', { class: 'line imphead' },
      el('span', { class: 'chips grow' }, i.points.map(filterChip)),
      el('small', {}, i.nickname),
      el('small', { 'aria-hidden': 'true' }, '·'),
      el('button', {
        type: 'button', class: 'timelink', onclick: () => moveTo(i.positionMs), 'aria-label': `${time(i.positionMs)}부터 듣기`,
      }, time(i.positionMs))),
    el('p', { class: 'body' }, i.body),
    el('div', { class: 'line impacts' },
      el('button', {
        type: 'button', class: 'agree', 'aria-pressed': String(i.agreed), 'aria-label': `나도, 공감 ${i.agreements}`,
        onclick: () => toggleAgreement(i),
      }, el('span', { class: 'heart', innerHTML: ICON_HEART }), `나도 ${i.agreements}`),
      !i.mine && el('button', { type: 'button', class: 'plain small', onclick: () => toggleReport(i.id) }, '신고')),
    reporting === i.id && reportForm(i.id)));
}

// ---------- 신고

const rerenderImpressions = () => {
  renderMap();
  if (sharedKey) renderShared();
};

async function toggleReport(id) {
  if (!await requireMember({ report: id })) return;
  reporting = reporting === id ? null : id;
  rerenderImpressions();
}

function reportForm(id) {
  const reason = el('select', { 'aria-label': '신고 사유' }, Object.entries(REASONS).map(([value, text]) => el('option', { value }, text)));
  const close = () => {
    reporting = null;
    rerenderImpressions();
  };
  return el('div', { class: 'report' }, reason,
    el('button', {
      type: 'button', class: 'small', onclick: async () => {
        const result = await change('POST', `/api/impressions/${id}/reports`, { reason: reason.value });
        if (result.ok) toast('신고했어요. 운영자가 확인할게요');
        else if (result.error.status === 404) toast(GONE);
        reporting = null;
        if (!result.ok && result.error.status === 404) {
          loadMap();
          if (sharedKey) loadShared();
        } else {
          rerenderImpressions();
        }
      },
    }, '신고하기'),
    el('button', { type: 'button', class: 'plain small', onclick: close }, '취소'));
}

// ---------- 추천

async function openRecommendations(startMs) {
  if (!await requireMember({ recommend: startMs })) return;
  await loadRecommendations(startMs);
}

/** 그사이 구간이 바뀌었으면 서버가 원래 대표 시점이 들어 있는 구간을 찾아 줍니다. 없으면 다시 고르게 합니다. */
async function loadRecommendations(startMs) {
  const result = await change('GET', `/api/tracks/${trackId}/recommendations?startMs=${startMs}&${filterQuery()}`);
  if (result.ok) {
    recommended = { startMs: result.data.segmentStartMs, tracks: result.data.tracks };
    renderMap();
  } else if (result.error.status === 404) {
    recommended = null;
    toast('구간이 바뀌었어요. 소름 지도에서 다시 골라 주세요');
    loadMap();
  }
}

/** 추천곡은 화면 가운데에 띄웁니다. 바깥을 누르거나 Esc를 누르면 닫힙니다. */
function modal(id) {
  const dialog = $(id);
  dialog.addEventListener('click', e => e.target === dialog && dialog.close());
  dialog.querySelector('.sheetclose').addEventListener('click', () => dialog.close());
  return dialog;
}
const sheet = modal('recommend');
sheet.addEventListener('close', () => { recommended = null; });

/** 구간의 감상 전체도 가운데에 띄웁니다. 감상의 시각을 누르면 닫고 그 대목으로 옮깁니다. */
const reader = modal('reader');
reader.addEventListener('close', () => {
  if (focus?.kind === 'position') {
    if (!reading) return;
    reading = false;
  } else {
    if (!openList) return;
    openList = null;
  }
  reporting = null;
  renderMap();
});
$('reader-list').addEventListener('click', e => e.target.closest('.time') && reader.close());

function renderReader(segment) {
  const position = focus?.kind === 'position' ? focus.at : null;
  const open = position !== null ? reading && openList
    : segment && openList?.fromMs === segment.startMs && openList.toMs === segment.endMs;
  if (!open) {
    if (reader.open) reader.close();
    return;
  }
  if (position !== null) {
    $('reader-time').textContent = `${time(position)} 앞뒤 3초`;
    $('reader-title').textContent = '이 대목의 감상';
    $('reader-meta').textContent = `감상 ${openList.items.length}편`;
  } else {
    $('reader-time').textContent = `${time(segment.startMs)} 구간`;
    $('reader-title').textContent = '이 구간의 감상';
    $('reader-meta').textContent = `포인트를 남긴 사람 ${segment.participants}명 · 감상 ${segment.impressionCount}편 · 공감순`;
  }
  $('reader-list').replaceChildren(...fill(impressionList(openList.items)));
  if (!reader.open) reader.showModal();
}

function renderRecommendations() {
  if (!recommended) {
    if (sheet.open) sheet.close();
    return;
  }
  $('recommend-time').textContent = `${time(recommended.startMs)} 구간`;
  $('recommend-list').replaceChildren(recommendationList(recommended.tracks));
  if (!sheet.open) sheet.showModal();
}

function recommendationList(tracks) {
  return el('div', { class: 'recommend' }, tracks.length
    ? el('ul', { class: 'rows' }, tracks.map(({ track, commonParticipants }) => el('li', {}, el('a', { class: 'row', href: `/tracks/${track.id}` },
      el('img', { class: 'cover', alt: '', loading: 'lazy', src: `https://i.ytimg.com/vi/${track.youtubeVideoId}/mqdefault.jpg` }),
      el('span', { class: 'text' }, el('strong', {}, track.title), el('span', {}, `${track.artistCredit} · ${track.albumTitle}`),
        el('small', {}, `나를 제외한 공통 참여자 ${commonParticipants}명`))))))
    : el('p', { class: 'empty' }, '아직 추천할 곡이 없어요'));
}

// ---------- 공유받은 소름

async function loadShared() {
  try {
    shared = await api('GET', `/api/tracks/${trackId}/shared-chills/${sharedKey}`);
  } catch (e) {
    shared = e.status === 404 ? null : shared;
    if (e.status !== 404) toast(e.message);
  }
  renderShared();
  return shared;
}

function renderShared() {
  $('shared').hidden = false;
  $('shared-chill').replaceChildren(shared
    ? el('article', { class: 'card' },
      el('div', { class: 'line' },
        el('button', { type: 'button', onclick: () => listenFrom(shared.positionMs) }, time(shared.positionMs)),
        el('span', { class: 'soft' }, '이 순간에 남긴 소름이에요')),
      shared.points.map(chip),
      shared.impressions.length > 0 && impressionList(shared.impressions))
    : el('p', { class: 'notice' }, '삭제된 소름이에요. 곡을 처음부터 들을 수 있어요'));
}

// ---------- 소름 지도

const filterQuery = () => {
  const [sentiment, element] = filter.split(':');
  return element ? `sentiment=${sentiment}&element=${element}` : '';
};

/**
 * ‘전체’는 좋음과 아쉬움을 모두 봅니다. 요소를 고르면 그 요소의 좋음 포인트를 보고, 그 옆의 전환으로 아쉬움으로 바꿉니다.
 * ‘전체’에서는 좋음·아쉬움을 가르지 않으므로 전환을 쓸 수 없게 두고, 어느 쪽도 눌린 모양으로 두지 않습니다.
 * 지금 무엇을 보고 있는지는 아래 한 줄로 적어 둡니다.
 */
function renderFilter() {
  const [sentiment, element] = filter.split(':');
  const chosen = element ? sentiment : 'POSITIVE';
  $('filter').replaceChildren(
    el('button', { type: 'button', class: 'chip', 'aria-pressed': String(!element), onclick: () => setFilter('') }, '전체'),
    el('span', { class: 'filtersep', 'aria-hidden': 'true' }),
    ...Object.entries(ELEMENTS).map(([e, text]) => el('button', {
      type: 'button', class: 'chip', 'data-tone': tone(chosen), 'aria-pressed': String(element === e),
      'aria-label': `${SENTIMENTS[chosen]} → ${text}`, onclick: () => setFilter(`${chosen}:${e}`),
    }, elementDot(e), text)),
    el('span', { class: 'switch' }, Object.entries(SENTIMENTS).map(([s, name]) => el('button', {
      type: 'button', 'data-tone': tone(s), 'aria-pressed': String(!!element && sentiment === s), disabled: !element,
      onclick: () => setFilter(`${s}:${element}`),
    }, name))),
    el('p', { class: 'filternote soft small' }, element
      ? `${SENTIMENTS[sentiment]} → ${ELEMENTS[element]} 포인트만 보고 있어요`
      : '좋음과 아쉬움, 모든 요소의 포인트를 보고 있어요. 요소를 고르면 그 요소의 좋음 포인트를 보고, 아쉬움으로 바꿀 수 있어요'));
}

function setFilter(value) {
  if (filter === value) return;
  filter = value;
  // 고른 위치의 감상을 보고 있었다면 새 필터로 다시 읽습니다.
  if (focus?.kind !== 'position') openList = null;
  recommended = null;
  reporting = null;
  renderFilter();
  loadMap();
}

async function loadMap() {
  const request = ++mapRequest;
  const filter = filterQuery();
  try {
    const loaded = await api('GET', `/api/tracks/${trackId}/map?${filter}`);
    const asked = openList;
    let list = asked;
    if (list) {
      const items = await api('GET', `/api/tracks/${trackId}/impressions?fromMs=${list.fromMs}&toMs=${list.toMs}&${filter}`);
      list = { ...list, items };
    }
    if (request !== mapRequest) return;
    map = loaded;
    // 읽는 사이에 다른 범위를 골랐으면 그쪽을 그대로 둡니다.
    if (openList === asked) openList = list;
    settleFocus();
    renderTimeline();
    renderMap();
  } catch (e) {
    if (request === mapRequest) toast(e.message);
  }
}

function showList(fromMs, toMs) {
  openList = openList?.fromMs === fromMs && openList.toMs === toMs ? null : { fromMs, toMs, items: [] };
  loadList();
}

/** 지도는 바뀌지 않았으므로 다시 받지 않고, 보려는 범위의 감상만 읽습니다. */
async function loadList() {
  const asked = openList;
  if (!asked) {
    renderMap();
    return;
  }
  try {
    const items = await api('GET', `/api/tracks/${trackId}/impressions?fromMs=${asked.fromMs}&toMs=${asked.toMs}&${filterQuery()}`);
    // 읽는 사이에 다른 범위를 골랐거나 지도를 새로 받았으면 그쪽 결과를 씁니다.
    if (openList !== asked) return;
    openList = { ...asked, items };
    renderMap();
  } catch (e) {
    if (openList === asked) toast(e.message);
  }
}

const isFocus = (kind, at) => focus?.kind === kind && focus.at === at;
/** replaceChildren은 배열과 false를 글자로 바꿔 넣으므로, 넣기 전에 펴고 빈 값을 뺍니다. */
const fill = (...nodes) => nodes.flat(Infinity).filter(n => n !== null && n !== undefined && n !== false);

/** 이전·다음 버튼으로 넘겨 볼 구간을 재생순으로 늘어놓습니다. */
function stops() {
  return map.segments.map(s => ({ kind: 'segment', at: s.startMs, segment: s })).sort((a, b) => a.at - b.at);
}

/** 고른 위치에서 이 거리 안의 감상을 함께 봅니다. */
const NEAR_MS = 3000;
const near = ms => ({ fromMs: Math.max(0, ms - NEAR_MS), toMs: ms + NEAR_MS });

/** 지도가 바뀌면 보던 곳을 다시 찾습니다. 없으면 참여자가 가장 많은 구간을 봅니다. */
function settleFocus() {
  if (focus?.kind === 'position') return;
  const items = stops();
  let found = items.find(i => isFocus(i.kind, i.at));
  if (!found && focus) found = items.find(i => i.segment.startMs <= focus.at && focus.at <= i.segment.endMs);
  found ??= [...items].sort((a, b) => b.segment.participants - a.segment.participants || a.at - b.at)[0];
  focus = found ? { kind: 'segment', at: found.at } : null;
  if (openList && (openList.fromMs !== found?.segment.startMs || openList.toMs !== found?.segment.endMs)) openList = null;
}

/** 구간을 골라 그 감상을 봅니다. seek이면 그 위치로 옮깁니다. */
function focusSegment(at, seek) {
  // 구간이나 대목에서 켠 반복은 보던 곳을 따라갑니다. 다른 곳으로 넘어가면 끕니다. 내 소름의 반복은 그대로 둡니다.
  if (loop && loop.source !== 'chill' && !isLoop('segment', at)) stopLoop();
  focus = { kind: 'segment', at };
  reporting = null;
  reading = false;
  openList = null;
  if (seek) moveTo(at);
  renderTimeline();
  renderMap();
}

/** 재생 막대, 지도의 빈 곳, 내 소름과 공유받은 소름의 시점으로 고른 위치로 옮기고, 그 위치의 감상을 봅니다. */
function listenFrom(ms) {
  moveTo(ms);
  focusAt(ms);
}

/** 고른 위치 앞뒤의 감상을 읽어 봅니다. 구간 안이어도 구간 전체가 아니라 그 대목의 감상만 봅니다. */
function focusAt(ms) {
  if (loop && loop.source !== 'chill' && !isLoop('position', ms)) stopLoop();
  focus = { kind: 'position', at: ms };
  reporting = null;
  reading = false;
  openList = { ...near(ms), items: [] };
  renderTimeline();
  loadList();
}

function openSegment(segment) {
  focusSegment(segment.startMs, true);
}

/** 이전·다음 버튼은 듣던 위치를 옮기지 않고 감상만 넘겨 봅니다. */
function step(by) {
  const items = stops();
  const next = focus?.kind === 'position'
    ? (by < 0 ? items.findLast(i => i.at < focus.at) : items.find(i => i.at > focus.at))
    : items[items.findIndex(i => isFocus(i.kind, i.at)) + by];
  if (next) focusSegment(next.at, false);
}
$('focus-prev').addEventListener('click', () => step(-1));
$('focus-next').addEventListener('click', () => step(1));

/**
 * 지도는 구간마다 봉우리 하나를 그립니다. 높이는 참여자 수, 너비는 구간의 길이를 따릅니다.
 * 초마다의 실제 분포가 아니라 구간을 봉우리로 나타낸 그림입니다.
 */
function renderTimeline() {
  const ends = [...map.segments.map(s => s.endMs), ...map.dotSeconds.map(s => s * 1000 + 1000)];
  playerDuration = player.durationMs() || 0;
  duration = Math.max(playerDuration, ...ends, 1);
  const left = ms => `${Math.min(ms / duration, 1) * 100}%`;
  const most = Math.max(1, ...map.segments.map(s => s.participants));
  const bumps = map.segments.map(s => ({
    segment: s,
    middle: (s.startMs + s.endMs) / 2,
    spread: Math.max((s.endMs - s.startMs) / 2, duration * 0.012),
    height: s.participants / most,
  }));
  const level = ms => Math.max(0, ...bumps.map(b => b.height * Math.exp(-(((ms - b.middle) / b.spread) ** 2))));
  const y = value => CURVE_BASE - value * (CURVE_BASE - CURVE_TOP);
  const line = Array.from({ length: 241 }, (_, i) => `${(i / 240 * 1000).toFixed(1)},${y(level(i / 240 * duration)).toFixed(1)}`).join(' L');
  const curve = el('div', { class: 'curve' });
  // 숫자로만 만든 그림입니다.
  curve.innerHTML = `<svg viewBox="0 0 1000 100" preserveAspectRatio="none" aria-hidden="true">`
    + `<path class="area" d="M0,${CURVE_BASE} L${line} L1000,${CURVE_BASE} Z"/><path class="stroke" d="M${line}"/></svg>`;
  playhead = el('span', { class: 'playhead' });
  $('timeline').replaceChildren(...fill(
    curve,
    ...bumps.map(b => el('button', {
      type: 'button', class: isFocus('segment', b.segment.startMs) ? 'peak on' : 'peak',
      style: `left:${left(b.middle)};top:${y(b.height)}%`, 'data-time': time(b.segment.startMs),
      title: `${time(b.segment.startMs)} 포인트를 남긴 사람 ${b.segment.participants}명`,
      'aria-label': `${time(b.segment.startMs)} 구간, 포인트를 남긴 사람 ${b.segment.participants}명`,
      'aria-pressed': String(isFocus('segment', b.segment.startMs)),
      onclick: () => openSegment(b.segment),
    })),
    // 구간 밖에 남은 소름은 누를 수 없는 옅은 눈금으로만 알립니다.
    ...map.dotSeconds.map(s => el('span', { class: 'mark', style: `left:${left(s * 1000)}` })),
    focus?.kind === 'position' && el('span', {
      class: 'near', style: `left:${left(near(focus.at).fromMs)};width:${(near(focus.at).toMs - near(focus.at).fromMs) / duration * 100}%`,
    }),
    ...ownChills().map(c => el('span', { class: c.before || c.unsaved ? 'tick loose' : 'tick', style: `left:${left(c.positionMs)}` })),
    playhead));
  $('axis').replaceChildren(...(duration > 1 ? [0, 0.25, 0.5, 0.75, 1].map(part => el('span', {}, time(duration * part))) : []));
  $('duration').textContent = playerDuration ? time(playerDuration) : '';
  $('seek').disabled = !playerDuration;
  tick();
}

/** 재생 위치 선과 현재 시각, 재생 막대, 지금 듣는 구간의 표시를 맞춥니다. */
function tick() {
  if (!playhead) return;
  if ((player.durationMs() || 0) !== playerDuration) {
    renderTimeline();
    return;
  }
  const ms = player.ready && !player.failed ? player.positionMs() : startAt ?? 0;
  playhead.style.left = `${Math.min(ms / duration, 1) * 100}%`;
  $('now').textContent = time(ms);
  if (!seeking) $('seek').value = playerDuration ? Math.round(ms / playerDuration * 1000) : 0;
  for (const card of $('segments').children) {
    const inside = ms >= Number(card.dataset.from) && ms <= Number(card.dataset.to);
    card.classList.toggle('now', inside);
    // 구간에 들어선 순간에만 깜박입니다. 카드를 다시 그려도 같은 구간에서는 다시 깜박이지 않습니다.
    if (inside && !playingIn.has(card.dataset.from)) card.classList.add('enter');
    if (inside) {
      playingIn.add(card.dataset.from);
    } else {
      playingIn.delete(card.dataset.from);
      card.classList.remove('enter');
    }
  }
}
/** 지금 재생 위치가 들어 있는 구간의 시작 시점입니다. */
const playingIn = new Set();
setInterval(tick, 250);

// 지도의 빈 곳을 누르면 그 위치로 옮깁니다. 곡 길이를 알기 전에는 옮기지 않습니다.
$('timeline').addEventListener('click', e => {
  if (e.target !== e.currentTarget || !playerDuration) return;
  const box = e.currentTarget.getBoundingClientRect();
  listenFrom(Math.floor((e.clientX - box.left) / box.width * duration));
});

/**
 * 소름이 모인 구간을 재생순 카드로 보여 줍니다. 카드는 구간끼리 견주는 자리이므로
 * 가장 많은 포인트 하나만 꼬리표로 붙입니다. 꼬리표의 바탕색이 좋음과 아쉬움을 알려 줍니다.
 */
function renderSegments() {
  $('segments-section').hidden = !map.segments.length;
  $('segments-meta').textContent = `구간 ${map.segments.length}곳 · 재생순`;
  $('segments').replaceChildren(...map.segments.map(s => {
    const top = [...s.points].sort((a, b) => b.participants - a.participants)[0];
    return el('button', {
      type: 'button', class: isFocus('segment', s.startMs) ? 'segcard on' : 'segcard', 'data-from': s.startMs, 'data-to': s.endMs,
      'aria-pressed': String(isFocus('segment', s.startMs)), onclick: () => openSegment(s),
    },
    el('span', { class: 'segtime' }, time(s.startMs)),
    el('span', { class: 'soft small' }, `포인트를 남긴 사람 ${s.participants}명`),
    top && el('span', {}, pointChip(top, `${top.participants}명`)),
    s.preview[0] && el('span', { class: 'quote' }, `“${s.preview[0].body}”`));
  }));
}

function renderMap() {
  const items = stops();
  const index = items.findIndex(i => isFocus(i.kind, i.at));
  const item = items[index];
  const position = focus?.kind === 'position' ? focus.at : null;
  $('focus-prev').disabled = position !== null ? !items.some(i => i.at < position) : index <= 0;
  $('focus-next').disabled = position !== null ? !items.some(i => i.at > position) : !items.length || index === items.length - 1;
  $('map-meta').textContent = items.length ? `구간 ${map.segments.length}곳` : '';
  $('focus-title').textContent = position !== null ? '이 대목의 감상' : '이 구간의 감상';
  renderSegments();
  renderRecommendations();
  renderReader(item?.segment);
  if (!items.length && !map.dotSeconds.length) {
    $('map').replaceChildren(el('p', { class: 'empty' }, '아직 포인트가 있는 소름이 없어요'));
  } else if (position !== null) {
    const list = openList?.items ?? [];
    const around = map.segments.find(s => s.startMs <= position && position <= s.endMs);
    $('map').replaceChildren(...fill(
      el('div', { class: 'focushead' },
        el('button', { type: 'button', class: 'bigtime', onclick: () => moveTo(position), 'aria-label': `${time(position)}부터 듣기` }, time(position)),
        el('small', {}, `앞뒤 3초의 감상 ${list.length}편`),
        loopToggle('position', position, position, '반복')),
      list.length ? impressionList(list.slice(0, SHOWN))
        : el('p', { class: 'empty' }, `${time(position)} 앞뒤 3초에는 아직 감상이 없어요. 이전·다음 버튼으로 가까운 구간을 볼 수 있어요`),
      (list.length > SHOWN || around) && el('div', { class: 'focusacts' },
        list.length > SHOWN && el('button', {
          type: 'button', class: 'morebtn', 'aria-haspopup': 'dialog', onclick: () => {
            reading = true;
            renderMap();
          },
        }, `감상 ${list.length}편 모두 보기`),
        around && el('button', { type: 'button', class: 'morebtn', onclick: () => focusSegment(around.startMs, false) },
          `${time(around.startMs)} 구간의 감상 ${around.impressionCount}편 보기`))));
  } else if (!item) {
    $('map').replaceChildren(el('p', { class: 'empty' }, '재생 막대나 지도에서 위치를 고르면 그 대목의 감상을 볼 수 있어요'));
  } else if (item.segment) {
    const s = item.segment;
    $('map').replaceChildren(...fill(
      el('div', { class: 'focushead' },
        el('button', { type: 'button', class: 'bigtime', onclick: () => moveTo(s.startMs), 'aria-label': `${time(s.startMs)}부터 듣기` }, time(s.startMs)),
        el('small', {}, `포인트를 남긴 사람 ${s.participants}명 · 감상 ${s.impressionCount}편`),
        // 화면의 시각은 누르면 들리는 구간 시작이고, 반복은 구간 가운데를 기준으로 합니다.
        loopToggle('segment', s.startMs, (s.startMs + s.endMs) / 2, '반복')),
      impressionList(s.preview.slice(0, SHOWN)),
      el('div', { class: 'focusacts' },
        s.impressionCount > Math.min(s.preview.length, SHOWN) && el('button', {
          type: 'button', class: 'morebtn', 'aria-haspopup': 'dialog', onclick: () => showList(s.startMs, s.endMs),
        }, `감상 ${s.impressionCount}편 모두 보기`),
        el('button', {
          type: 'button', class: 'primary recbtn', 'aria-haspopup': 'dialog', onclick: () => openRecommendations(s.startMs),
        }, el('span', {}, '이 구간에 포인트를 남긴 사람들의 다른 곡'), el('span', { 'aria-hidden': 'true' }, '→')))));
  }
  tick();
}

// ---------- 시작

async function addPending() {
  const items = pending.all();
  for (let i = 0; i < items.length; i += 500) {
    const part = items.slice(i, i + 500);
    chills = await api('POST', `/api/tracks/${trackId}/chills`, { chills: part }, me.id);
    pending.remove(part.map(c => c.key));
  }
}

async function start() {
  // 로그인 화면을 다녀왔다면 듣던 위치와 필터를 되돌립니다.
  const login = pending.open(trackId);
  const [sentiment, element] = (login?.filter ?? '').split(':');
  if (SENTIMENTS[sentiment] && ELEMENTS[element]) filter = login.filter;
  if (login && login.positionMs !== null && login.positionMs !== undefined) startAt = login.positionMs;
  renderFilter();
  renderMine();
  const sharedLoaded = sharedKey ? loadShared() : null;
  try {
    await refreshMember();
    if (login && me) {
      await addPending();
      if (login.mine) {
        location.assign('/me/chills');
        return;
      }
      if (login.key) selected = login.key;
      if (login.share) sharing = login.share;
      if (login.report) reporting = login.report;
      renderMine();
      if (login.agree) await agree(login.agree, true);
    }
  } catch (e) {
    toast(e.message);
    renderAccount();
  }
  // 하려던 동작이나 쓰던 글이 내 소름에 있으면 그곳을 보여 줍니다.
  const resumeMine = selected || sharing;
  await loadMap();
  if (resumeMine) showMine();
  if (login?.recommend !== undefined && me) await loadRecommendations(login.recommend);
  // 다른 탭에서 로그인한 상태라면 이 탭의 로그인 전 소름을 추가할지 묻습니다.
  offerPending();
  const found = await sharedLoaded;
  if (found && startAt === null) moveTo(found.positionMs);
}

// 다른 화면에 갔다가 저장된 화면 그대로 돌아온 경우입니다. 로그인을 중단한 것이 아니라면 감상실을 떠난 것으로 봅니다.
addEventListener('pageshow', e => {
  if (!e.persisted) return;
  if (!pending.isLoggingIn()) pending.leave();
  location.reload();
});

start();
