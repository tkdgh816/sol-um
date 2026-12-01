import { api, currentMember, el, goLogin, logout, showAccount } from './api.js';
import { DELETE_CHILL_CONFIRM, label, time } from './labels.js';
import { leave } from './pending.js';

// 감상실이 아닌 화면에 왔으므로 로그인 전 소름을 버립니다.
leave();
addEventListener('pageshow', e => e.persisted && location.reload());

const $ = id => document.getElementById(id);
const toast = text => { $('toast').textContent = text; };

let me = null;
let tracks = [];
let selected = null;
let chills = [];

async function start() {
  try {
    me = await currentMember();
    if (!me) {
      goLogin();
      return;
    }
    showAccount(me, goLogin, async () => {
      await logout();
      location.assign('/');
    });
    tracks = await api('GET', '/api/me/tracks', undefined, me.id);
    renderTracks();
  } catch (e) {
    toast(e.message);
  }
}

function renderTracks() {
  $('tracks').replaceChildren(tracks.length ? el('ul', { class: 'rows' }, tracks.map(t => el('li', {},
    el('button', {
      type: 'button', class: 'row rowbutton', 'aria-pressed': String(selected?.track.id === t.track.id), onclick: () => select(t),
    },
    el('img', { class: 'cover', alt: '', loading: 'lazy', src: `https://i.ytimg.com/vi/${t.track.youtubeVideoId}/mqdefault.jpg` }),
    el('span', { class: 'text' }, el('strong', {}, t.track.title), el('span', {}, t.track.artistCredit),
      el('small', {}, `${t.track.albumTitle} · 소름 ${t.chillCount}개`))))))
    : el('p', { class: 'empty' }, '아직 남긴 소름이 없어요'));
}

async function select(track) {
  try {
    chills = await api('GET', `/api/tracks/${track.track.id}/chills`, undefined, me.id);
    selected = track;
    renderTracks();
    renderChills();
    $('detail').hidden = false;
    $('detail').scrollIntoView({ block: 'nearest' });
  } catch (e) {
    toast(e.message);
  }
}

/** 서버가 재생순으로 줍니다. 최근 남긴 순은 남긴 일시가 늦은 소름부터입니다. */
function renderChills() {
  $('detail-title').textContent = `${selected.track.title} · ${selected.track.artistCredit}`;
  let items = $('empty-only').checked ? chills.filter(c => !c.points.length) : [...chills];
  if ($('sort').value === 'recent') items.sort((a, b) => b.markedAt.localeCompare(a.markedAt) || b.id - a.id);
  $('chills').replaceChildren(...(items.length ? items.map(chill => el('article', { class: 'card' },
    el('div', { class: 'line' },
      el('a', { class: 'button', href: `/tracks/${selected.track.id}?t=${chill.positionMs}`, 'aria-label': `감상실에서 ${time(chill.positionMs)}부터 듣기` }, time(chill.positionMs)),
      el('small', { class: 'grow' }, new Date(chill.markedAt).toLocaleString('ko-KR', { dateStyle: 'medium', timeStyle: 'short' })),
      el('button', { type: 'button', class: 'plain', onclick: () => remove(chill) }, '삭제')),
    chill.points.map(p => el('span', { class: 'chip' }, label(p))),
    chill.impressions.map(i => el('p', { class: 'body' }, i.body))))
    : [el('p', { class: 'empty' }, '조건에 맞는 소름이 없어요')]));
}

async function remove(chill) {
  if ((chill.points.length || chill.impressions.length) && !confirm(DELETE_CHILL_CONFIRM)) return;
  try {
    await api('DELETE', `/api/chills/${chill.id}`, undefined, me.id);
  } catch (e) {
    if (e.status === 401) {
      goLogin();
      return;
    }
    if (e.status !== 404) {
      toast(e.message);
      return;
    }
  }
  chills = chills.filter(c => c.id !== chill.id);
  selected.chillCount = chills.length;
  if (!chills.length) {
    tracks = tracks.filter(t => t !== selected);
    selected = null;
    $('detail').hidden = true;
  } else {
    renderChills();
  }
  renderTracks();
}

$('sort').addEventListener('change', renderChills);
$('empty-only').addEventListener('change', renderChills);
start();
