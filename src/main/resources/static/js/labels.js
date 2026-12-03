import { el } from './api.js';

export const SENTIMENTS = { POSITIVE: '좋음', DISAPPOINTING: '아쉬움' };
export const ELEMENTS = { MELODY: '멜로디', LYRICS: '가사', VOCAL: '보컬', MOOD: '분위기', INSTRUMENT: '악기', RHYTHM: '리듬', HARMONY: '화음·코드 진행' };

export const REASONS = { ABUSE: '욕설·혐오', PRIVACY: '개인정보', SPAM: '광고·도배', OTHER: '기타' };

export const label = p => `${SENTIMENTS[p.sentiment]} → ${ELEMENTS[p.element]}`;
export const tone = sentiment => sentiment === 'POSITIVE' ? 'good' : 'bad';

/**
 * 포인트 꼬리표입니다. 요소 이름만 적고 좋음과 아쉬움은 바탕색으로, 요소는 앞의 점 색으로 구분합니다.
 * 색을 볼 수 없는 경우를 위해 감정 이름은 화면 낭독기가 읽는 글자와 툴팁으로 남깁니다. extra는 뒤에 붙일 수입니다.
 */
export const pointChip = (p, extra) => el('span', { class: `chip ${tone(p.sentiment)}`, title: label(p) },
  el('span', { class: 'sr' }, SENTIMENTS[p.sentiment] + ' '), elementDot(p.element), ELEMENTS[p.element], extra === undefined ? null : ` ${extra}`);
/** 요소마다 정해 둔 색의 점입니다. 색은 app.css의 el-요소 이름에 있습니다. */
export const elementDot = element => el('i', { class: `eldot el-${element}`, 'aria-hidden': 'true' });
/** 소름의 재생 시점은 초 단위로 내려 기록합니다. */
export const toSecond = ms => ms - ms % 1000;
export const time = ms =>`${Math.floor(ms / 60000)}:${String(Math.floor(ms / 1000) % 60).padStart(2, '0')}`;
export const DELETE_CHILL_CONFIRM = '소름을 삭제하면 포인트와 감상, 받은 공감도 함께 삭제돼요';
