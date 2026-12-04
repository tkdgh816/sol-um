const TOKENS = 'solum.auth';
const RETURN_TO = 'solum.returnTo';
const BACK_TO = 'solum.backTo';

export class ApiError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

/** 토큰은 탭끼리 함께 쓰도록 localStorage에 둡니다. 한 탭에서 로그인하거나 로그아웃하면 다른 탭에도 적용됩니다. */
export const tokens = {
  read() {
    try {
      const value = JSON.parse(localStorage.getItem(TOKENS));
      return value?.accessToken && value.refreshToken ? value : null;
    } catch {
      return null;
    }
  },
  save: value => localStorage.setItem(TOKENS, JSON.stringify(value)),
  clear: () => localStorage.removeItem(TOKENS),
};

/** memberId는 화면이 알고 있는 회원입니다. 토큰의 회원과 다르면 서버가 저장을 거절합니다. */
async function send(method, path, body, memberId, withToken = true) {
  const headers = {};
  const accessToken = withToken && tokens.read()?.accessToken;
  if (accessToken) headers.Authorization = 'Bearer ' + accessToken;
  if (memberId) headers['X-Solum-Member'] = String(memberId);
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  let response;
  try {
    response = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new ApiError(0, 'NETWORK', '연결하지 못했어요. 잠시 뒤 다시 시도해 주세요.');
  }
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = null;
  }
  if (!response.ok) throw new ApiError(response.status, data?.code, data?.message ?? '요청을 처리하지 못했어요.');
  return data;
}

/**
 * 만료된 접근 토큰을 갱신합니다. 갱신 토큰은 한 번만 쓸 수 있으므로 탭끼리 차례를 지키고,
 * 다른 요청이나 다른 탭이 이미 갱신했으면 그 토큰을 씁니다.
 */
function refresh(failedAccessToken) {
  const run = async () => {
    const current = tokens.read();
    if (!current) return false;
    if (current.accessToken !== failedAccessToken) return true;
    let issued;
    try {
      issued = await send('POST', '/api/auth/refresh', { refreshToken: current.refreshToken }, undefined, false);
    } catch (e) {
      // 연결이나 서버의 일시 장애는 로그인이 풀린 것이 아니므로 그대로 알립니다.
      if (e.status === 0 || e.status >= 500) throw e;
      if (e.status === 401 && tokens.read()?.refreshToken === current.refreshToken) tokens.clear();
      return false;
    }
    if (tokens.read()?.refreshToken === current.refreshToken) {
      tokens.save(issued);
      return true;
    }
    // 갱신하는 사이 다른 탭에서 로그아웃했거나 다른 회원이 로그인했습니다. 새 토큰은 저장하지 않고 서버에서도 끊습니다.
    await authApi('logout', { refreshToken: issued.refreshToken }).catch(() => {});
    return !!tokens.read();
  };
  return navigator.locks ? navigator.locks.request('solum.refresh', run) : run();
}

export async function api(method, path, body, memberId) {
  const used = tokens.read()?.accessToken;
  try {
    return await send(method, path, body, memberId);
  } catch (e) {
    if (e.status !== 401 || !used || !await refresh(used)) throw e;
    return send(method, path, body, memberId);
  }
}

/** 토큰 없이 보내는 로그인 절차의 요청입니다. */
export const authApi = (path, body) => send('POST', '/api/auth/' + path, body, undefined, false);

export async function currentMember() {
  try {
    const me = await api('GET', '/api/me');
    return me.id ? me : null;
  } catch (e) {
    if (e.status === 401) return null;
    throw e;
  }
}

export async function logout() {
  const current = tokens.read();
  tokens.clear();
  if (current) await authApi('logout', { refreshToken: current.refreshToken }).catch(() => {});
}

/**
 * 한 회원의 정보만 보여 주는 화면에서 씁니다. 다른 탭에서 로그아웃하거나 다른 회원으로 로그인하면
 * 이전 회원의 내용을 남기지 않도록 화면을 다시 엽니다. 토큰만 갱신된 경우는 그대로 둡니다.
 */
export function reloadOnMemberChange(shown) {
  addEventListener('storage', async e => {
    const me = shown();
    if (e.key !== TOKENS || !me) return;
    if (tokens.read() && (await currentMember().catch(() => me))?.id === me.id) return;
    location.reload();
  });
}

/** 다른 사이트로 보내지 않도록 이 서비스의 화면 경로만 허용합니다. */
const safePath = path => (/^\/((\?|search\/(tracks|artists|albums)\?)[\w%.~=&+-]*|tracks\/\d+(\?(chill=[0-9a-f-]{36}|t=\d{1,8}))?|albums\/\d+|me\/chills)?$/
  .test(path ?? '') ? path : '/');

/** 로그인 뒤 돌아올 곳입니다. */
export const returnTo = () => safePath(sessionStorage.getItem(RETURN_TO));

/** 로그인 화면의 돌아가기가 향할 곳입니다. 로그인해야 볼 수 있는 화면에서 왔으면 그 화면에 들어오기 전 화면입니다. */
export function backFromLogin() {
  const back = sessionStorage.getItem(BACK_TO);
  return back === null ? returnTo() : safePath(back);
}

/**
 * required는 로그인해야 볼 수 있는 화면이 스스로 로그인으로 보낼 때입니다. 그 화면으로 돌아가면 다시 로그인으로 보내므로
 * 방문 기록에서 그 화면을 로그인 화면으로 바꾸고, 돌아가기는 그 화면에 들어오기 전 화면으로 보냅니다.
 */
export function goLogin({ required = false } = {}) {
  const here = location.pathname + location.search;
  sessionStorage.setItem(RETURN_TO, here);
  if (!required) {
    sessionStorage.removeItem(BACK_TO);
    location.assign('/login');
    return;
  }
  let from = null;
  try {
    const url = new URL(document.referrer);
    if (url.origin === location.origin) from = url.pathname + url.search;
  } catch {
    from = null;
  }
  sessionStorage.setItem(BACK_TO, from && from !== here ? from : '/');
  location.replace('/login');
}

export function el(tag, props = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(props)) {
    if (key.startsWith('on')) node.addEventListener(key.slice(2), value);
    else if (key === 'class') node.className = value;
    else if (key in node) node[key] = value;
    else node.setAttribute(key, value);
  }
  node.append(...children.flat(Infinity).filter(c => c !== null && c !== undefined && c !== false));
  return node;
}

export function showAccount(me, onLogin, onLogout) {
  document.getElementById('account').replaceChildren(...(me
    ? [me.admin && el('a', { href: '/admin' }, '운영'), el('a', { href: '/nickname' }, me.nickname), el('button', { type: 'button', class: 'plain', onclick: onLogout }, '로그아웃')]
    : [el('button', { type: 'button', class: 'plain', onclick: onLogin }, '로그인')]).filter(Boolean));
}

let toastTimer;

/** 화면 아래에 결과를 잠시 띄웁니다. 어느 위치에서 눌러도 보입니다. */
export function toast(text) {
  const node = document.getElementById('toast');
  node.textContent = text;
  clearTimeout(toastTimer);
  if (text) toastTimer = setTimeout(() => { node.textContent = ''; }, 6000);
}

// 머리 메뉴에서 지금 보고 있는 화면을 표시합니다.
for (const link of document.querySelectorAll('.menu a')) {
  if (link.pathname === location.pathname) link.setAttribute('aria-current', 'page');
}
