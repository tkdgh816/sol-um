import { api, currentMember, el, goLogin, logout, reloadOnMemberChange, showAccount, toast } from './api.js';
import { REASONS, time } from './labels.js';
import { leave } from './pending.js';

leave();

const $ = id => document.getElementById(id);
let me = null;

reloadOnMemberChange(() => me);

async function act(path) {
  try {
    const result = await api('POST', '/api/admin/' + path, undefined, me.id);
    await load();
    return result;
  } catch (e) {
    toast(e.message);
    return null;
  }
}

function card(review) {
  const reasons = Object.entries(review.openReports).map(([reason, n]) => el('span', { class: 'chip' }, `${REASONS[reason]} ${n}`));
  return el('article', { class: 'card' },
    el('p', { class: 'body' }, review.body),
    el('small', {}, `${review.nickname} · `, el('a', { href: `/tracks/${review.trackId}?t=${review.positionMs}` }, `감상실 ${time(review.positionMs)}`)),
    el('div', {}, reasons),
    el('div', { class: 'line' },
      review.hidden
        ? el('button', { type: 'button', onclick: () => act(`impressions/${review.impressionId}/unhide`) }, '숨김 해제')
        : [el('button', { type: 'button', onclick: () => act(`impressions/${review.impressionId}/hide`) }, '숨김'),
          el('button', { type: 'button', onclick: () => act(`impressions/${review.impressionId}/keep`) }, '유지')],
      el('button', {
        type: 'button', class: 'plain', onclick: async () => {
          if (!confirm(`${review.nickname}의 닉네임을 임의의 이름으로 바꿀까요?`)) return;
          const member = await act(`members/${review.memberId}/nickname-reset`);
          if (member) toast(`닉네임을 ${member.nickname}(으)로 바꿨어요`);
        },
      }, '닉네임 초기화')));
}

async function load() {
  const reviews = await api('GET', '/api/admin/reviews', undefined, me.id);
  const render = (id, items, empty) => $(id).replaceChildren(...(items.length ? items.map(card) : [el('p', { class: 'empty' }, empty)]));
  render('open', reviews.filter(r => !r.hidden), '검토할 신고가 없어요');
  render('hidden', reviews.filter(r => r.hidden), '숨긴 감상이 없어요');
}

async function start() {
  try {
    me = await currentMember();
    if (!me?.admin) {
      location.replace('/');
      return;
    }
    showAccount(me, goLogin, async () => {
      await logout();
      location.assign('/');
    });
    await load();
  } catch (e) {
    toast(e.message);
  }
}
start();
