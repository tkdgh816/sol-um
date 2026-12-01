export const SENTIMENTS = { POSITIVE: '좋음', DISAPPOINTING: '아쉬움' };
export const ELEMENTS = { MELODY: '멜로디', LYRICS: '가사', VOCAL: '보컬', MOOD: '분위기', INSTRUMENT: '악기', RHYTHM: '리듬', HARMONY: '화음·코드 진행' };

export const REASONS = { ABUSE: '욕설·혐오', PRIVACY: '개인정보', SPAM: '광고·도배', OTHER: '기타' };

export const label = p => `${SENTIMENTS[p.sentiment]} → ${ELEMENTS[p.element]}`;
export const time = ms => `${Math.floor(ms / 60000)}:${String(Math.floor(ms / 1000) % 60).padStart(2, '0')}`;
export const DELETE_CHILL_CONFIRM = '소름을 삭제하면 포인트와 감상, 받은 공감도 함께 삭제돼요';
