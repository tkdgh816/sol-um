import { api, currentMember, el, goLogin, logout, showAccount, tokens } from './api.js';
import { DELETE_CHILL_CONFIRM, ELEMENTS, REASONS, SENTIMENTS, label, time } from './labels.js';
import * as pending from './pending.js';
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
const toast = text => { $('toast').textContent = text; };

let me = null;
let chills = [];
let selected = null;
let sharing = null;
let shared = null;
let map = { segments: [], dotSeconds: [] };
let openList = null;
let mapRequest = 0;
let lastMarkedAt = -Infinity;
let pausedMark = null;
/** 로그인 전 소름을 추가할지 답한 뒤 이어갈 동작입니다. 버리면 취소합니다. */
let afterOffer = null;
let reporting = null;
let recommended = null;
let flushing = false;
/** 재생을 시작할 위치. 로그인 전에 듣던 곳, 공유받은 소름, 내가 남긴 소름에서 고른 시점 순으로 정합니다. */
let startAt = /^\d{1,8}$/.test(query.get('t') ?? '') ? Number(query.get('t')) : null;
const drafts = new Map();
const editing = new Map();

const player = new RoomPlayer({
  videoId: room.dataset.video,
  // 위치만 맞추고 재생은 사용자가 시작합니다.
  onReady: () => startAt !== null && player.moveTo(startAt),
  onChange: () => {
    $('chill').disabled = !player.canMark();
    $('unplayable').hidden = !player.failed;
    renderTimeline();
  },
  onMove: () => { pausedMark = null; },
  onError: () => {},
});

function moveTo(ms) {
  startAt = ms;
  player.moveTo(ms);
}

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
    if (kept) selected = kept.drafts[0]?.key ?? chills.find(c => c.impressions.some(i => editing.has(i.id)))?.key ?? selected;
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
  offerPending();
  renderMine();
});
$('offer-drop').addEventListener('click', () => {
  pending.remove(pending.all().map(c => c.key));
  pausedMark = null;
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
  pending.beginLogin({ ...resume, positionMs, filter: $('filter').value });
  goLogin();
  return false;
}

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
  if (player.isPaused() && pausedMark) {
    toast('이미 이 순간에 소름을 남겼어요');
    return;
  }
  lastMarkedAt = now;
  const chill = { key: crypto.randomUUID(), positionMs: player.positionMs(), markedAt: new Date().toISOString() };
  if (player.isPaused()) pausedMark = chill.key;
  // 다른 탭에서 로그인했다면 새 소름은 바로 회원 기록이 됩니다.
  if (!me && tokens.read()) await syncMember();
  if (!me) {
    pending.add(chill);
    marked(chill);
    return;
  }
  try {
    chills = await api('POST', `/api/tracks/${trackId}/chills`, { chills: [chill] }, me.id);
    marked(chill);
  } catch (e) {
    if (e.status === 401 || e.code === 'MEMBER_CHANGED') {
      pending.add(chill);
      if (e.status === 401) signedOut();
      else await refreshMember().catch(() => signedOut());
      renderMine();
      toast(e.status === 401 ? '로그인이 풀렸어요. 다시 로그인하면 이 소름을 기록에 추가할게요'
        : '다른 회원으로 로그인되어 있어요. 이 소름은 이 탭에만 남아 있어요');
    } else if (e.status === 0 || e.status >= 500) {
      pending.addUnsaved(chill, me.id);
      renderMine();
      toast('아직 저장하지 못했어요. 연결되면 다시 저장할게요');
    } else {
      if (pausedMark === chill.key) pausedMark = null;
      toast('소름을 저장하지 못했어요. 다시 남겨 주세요');
    }
  }
});

function marked(chill) {
  renderMine();
  toast(`${time(chill.positionMs)}에 소름을 남겼어요. 포인트를 고르면 소름 지도에 함께 표시돼요`);
}

// ---------- 내 소름

function renderMine() {
  const before = pending.all().map(c => ({ ...c, before: true }));
  const unsaved = me ? pending.unsaved(me.id).map(c => ({ ...c, unsaved: true })) : [];
  const items = [...chills, ...unsaved, ...before]
    .sort((a, b) => a.positionMs - b.positionMs || a.markedAt.localeCompare(b.markedAt) || (a.id ?? 0) - (b.id ?? 0));
  $('mine').replaceChildren(...(items.length ? items.map(chillCard) : [el('p', { class: 'empty' }, '아직 남긴 소름이 없어요')]));
}

function chillCard(chill) {
  if (chill.unsaved) {
    return el('article', { class: 'card' }, el('div', { class: 'line' },
      el('button', { type: 'button', onclick: () => moveTo(chill.positionMs) }, time(chill.positionMs)),
      el('span', { class: 'soft grow' }, '아직 저장하지 못했어요'),
      el('button', { type: 'button', class: 'plain', onclick: () => removeChill(chill) }, '삭제')));
  }
  const isOpen = selected === chill.key && !chill.before;
  return el('article', { class: 'card' },
    el('div', { class: 'line' },
      el('button', { type: 'button', onclick: () => moveTo(chill.positionMs), 'aria-label': `${time(chill.positionMs)}부터 듣기` }, time(chill.positionMs)),
      el('button', { type: 'button', class: 'plain grow', 'aria-expanded': String(isOpen), onclick: () => select(chill) },
        chill.before ? '포인트 고르기 (로그인 전 소름)' : chill.points.length ? '포인트와 감상' : '포인트 고르기'),
      el('button', { type: 'button', class: 'plain', onclick: () => share(chill) }, '소름 공유'),
      el('button', { type: 'button', class: 'plain', onclick: () => removeChill(chill) }, '삭제')),
    chill.points?.map(p => el('span', { class: 'chip' }, label(p))),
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
    const filled = chill.points.length || chill.impressions.length;
    if (filled && !confirm(DELETE_CHILL_CONFIRM)) return;
    const result = await change('DELETE', `/api/chills/${chill.id}`);
    if (!result.ok && result.error.status !== 404) return;
    chills = chills.filter(c => c.key !== chill.key);
    drafts.delete(chill.key);
    if (filled) loadMap();
    if (chill.key === sharedKey) loadShared();
  }
  if (pausedMark === chill.key) pausedMark = null;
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

function editor(chill) {
  const linked = new Set(chill.impressions.flatMap(i => i.pointIds));
  const groups = Object.entries(SENTIMENTS).map(([sentiment, name]) => [
    el('strong', {}, name),
    el('div', { class: 'points' }, Object.entries(ELEMENTS).map(([element, text]) => {
      const point = chill.points.find(p => p.sentiment === sentiment && p.element === element);
      return el('button', {
        type: 'button', 'aria-pressed': String(!!point), disabled: !!point && linked.has(point.id),
        title: point && linked.has(point.id) ? '감상에 연결된 포인트는 바꿀 수 없어요' : '',
        onclick: () => point ? apply('DELETE', `/api/chills/${chill.id}/points/${point.id}`)
          : apply('POST', `/api/chills/${chill.id}/points`, { points: [{ sentiment, element }] }),
      }, text);
    })),
  ]);
  return el('div', {}, groups, chill.impressions.map(i => ownImpression(chill, i)), chill.points.length > 0 && writeForm(chill));
}

function textBox(value, onInput) {
  const counter = el('small', {});
  const submit = el('button', {});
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
  const draft = drafts.get(chill.key) ?? { body: '', points: [] };
  drafts.set(chill.key, draft);
  const box = textBox(draft.body, v => { draft.body = v; });
  box.submit.textContent = '감상 남기기';
  return el('form', {
    onsubmit: async e => {
      e.preventDefault();
      const pointIds = draft.points.filter(id => chill.points.some(p => p.id === id));
      if (!pointIds.length) {
        toast('감상에 연결할 포인트를 하나 이상 골라 주세요');
        return;
      }
      box.submit.disabled = true;
      const result = await change('POST', `/api/chills/${chill.id}/impressions`, { body: draft.body, pointIds });
      box.submit.disabled = false;
      if (!result.ok) return;
      drafts.delete(chill.key);
      updated(result.data);
    },
  },
  el('fieldset', { 'aria-label': '감상에 연결할 포인트' }, chill.points.map(p => el('label', {},
    el('input', {
      type: 'checkbox', checked: draft.points.includes(p.id),
      onchange: e => { draft.points = e.target.checked ? [...draft.points, p.id] : draft.points.filter(id => id !== p.id); },
    }), ' ' + label(p)))),
  box.area, el('div', { class: 'line' }, box.submit, box.counter));
}

function ownImpression(chill, impression) {
  const chips = impression.pointIds.map(id => el('span', { class: 'chip' }, label(chill.points.find(p => p.id === id))));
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
  }, chips, box.area, el('div', { class: 'line' }, box.submit, el('button', { type: 'button', class: 'plain', onclick: stop }, '취소'), box.counter));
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

function impressionList(items) {
  if (!items.length) return el('p', { class: 'empty' }, '아직 남겨진 감상이 없어요');
  return items.map(i => el('div', { class: 'impression' },
    el('p', { class: 'body' }, i.body),
    el('button', {
      type: 'button', class: 'agree', 'aria-pressed': String(i.agreed), 'aria-label': `나도, 공감 ${i.agreements}`,
      onclick: () => toggleAgreement(i),
    }, `나도 ${i.agreements}`),
    el('small', {}, `${i.nickname} · ${time(i.positionMs)} `), i.points.map(p => el('span', { class: 'chip' }, label(p))),
    !i.mine && el('button', { type: 'button', class: 'plain small', onclick: () => toggleReport(i.id) }, '신고'),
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

async function toggleRecommendations(startMs) {
  if (!await requireMember({ recommend: startMs })) return;
  if (recommended?.startMs === startMs) {
    recommended = null;
    renderMap();
    return;
  }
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
        el('button', { type: 'button', onclick: () => moveTo(shared.positionMs) }, time(shared.positionMs)),
        el('span', { class: 'soft' }, '이 순간에 남긴 소름이에요')),
      shared.points.map(p => el('span', { class: 'chip' }, label(p))),
      shared.impressions.length > 0 && impressionList(shared.impressions))
    : el('p', { class: 'notice' }, '삭제된 소름이에요. 곡을 처음부터 들을 수 있어요'));
}

// ---------- 소름 지도

const filterQuery = () => {
  const [sentiment, element] = $('filter').value.split(':');
  return element ? `sentiment=${sentiment}&element=${element}` : '';
};

$('filter').append(el('option', { value: '' }, '전체'), ...Object.entries(SENTIMENTS).map(([s, name]) =>
  el('optgroup', { label: name }, Object.entries(ELEMENTS).map(([e, text]) => el('option', { value: `${s}:${e}` }, `${name} → ${text}`)))));
$('filter').addEventListener('change', () => {
  openList = null;
  recommended = null;
  reporting = null;
  loadMap();
});

async function loadMap() {
  const request = ++mapRequest;
  const filter = filterQuery();
  try {
    const loaded = await api('GET', `/api/tracks/${trackId}/map?${filter}`);
    let list = openList;
    if (list) {
      const items = await api('GET', `/api/tracks/${trackId}/impressions?fromMs=${list.fromMs}&toMs=${list.toMs}&${filter}`);
      list = { ...list, items };
    }
    if (request !== mapRequest) return;
    map = loaded;
    openList = list;
    renderTimeline();
    renderMap();
  } catch (e) {
    if (request === mapRequest) toast(e.message);
  }
}

function showList(fromMs, toMs) {
  openList = openList?.fromMs === fromMs && openList.toMs === toMs ? null : { fromMs, toMs, items: [] };
  loadMap();
}

function openDot(second) {
  moveTo(second * 1000);
  openList = null;
  showList(second * 1000, second * 1000 + 999);
}

function renderTimeline() {
  const ends = [...map.segments.map(s => s.endMs), ...map.dotSeconds.map(s => s * 1000 + 1000)];
  const duration = Math.max(player?.durationMs() || 0, ...ends, 1);
  const at = ms => `${ms / duration * 100}%`;
  $('timeline').replaceChildren(
    ...map.segments.map(s => el('button', {
      type: 'button', style: `left:${at(s.startMs)};width:${at(s.endMs - s.startMs)}`,
      title: `${time(s.startMs)} 포인트를 남긴 사람 ${s.participants}명`, 'aria-label': `${time(s.startMs)} 구간, 포인트를 남긴 사람 ${s.participants}명`,
      onclick: () => moveTo(s.startMs),
    })),
    ...map.dotSeconds.map(s => el('button', {
      type: 'button', class: 'dot', style: `left:${at(s * 1000)}`, title: time(s * 1000), 'aria-label': `${time(s * 1000)} 개별 재생 시점`,
      onclick: () => openDot(s),
    })));
}

function renderMap() {
  if (!map.segments.length && !map.dotSeconds.length) {
    $('map').replaceChildren(el('p', { class: 'empty' }, '아직 포인트가 있는 소름이 없어요'));
    return;
  }
  const isOpen = (from, to) => openList?.fromMs === from && openList.toMs === to;
  $('map').replaceChildren(
    ...map.segments.map(s => el('article', { class: 'card' },
      el('div', { class: 'line' },
        el('button', { type: 'button', onclick: () => moveTo(s.startMs) }, time(s.startMs)),
        el('strong', {}, `포인트를 남긴 사람 ${s.participants}명`)),
      s.points.map(p => el('span', { class: 'chip' }, `${label(p)} ${p.participants}`)),
      el('p', { class: 'soft' }, '공감순 감상'),
      isOpen(s.startMs, s.endMs) ? impressionList(openList.items) : impressionList(s.preview),
      s.impressionCount > s.preview.length && el('button', { type: 'button', class: 'plain', onclick: () => showList(s.startMs, s.endMs) },
        isOpen(s.startMs, s.endMs) ? '접기' : `감상 ${s.impressionCount}편 모두 보기`),
      el('button', {
        type: 'button', class: 'plain', 'aria-expanded': String(recommended?.startMs === s.startMs), onclick: () => toggleRecommendations(s.startMs),
      }, '이 구간에 포인트를 남긴 사람들의 다른 곡'),
      recommended?.startMs === s.startMs && recommendationList(recommended.tracks))),
    ...map.dotSeconds.map(s => el('article', { class: 'card' },
      el('div', { class: 'line' }, el('button', { type: 'button', onclick: () => openDot(s) }, time(s * 1000)), el('span', { class: 'soft' }, '개별 재생 시점')),
      isOpen(s * 1000, s * 1000 + 999) && impressionList(openList.items))));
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
  if (login?.filter) $('filter').value = login.filter;
  if (login && login.positionMs !== null && login.positionMs !== undefined) startAt = login.positionMs;
  renderMine();
  const sharedLoaded = sharedKey ? loadShared() : null;
  try {
    await refreshMember();
    if (login && me) {
      await addPending();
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
  await loadMap();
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
