// 솔음 서비스 워커입니다.
// 노래는 YouTube에서 받아 재생하므로 연결 없이 쓸 수 있는 기능은 없습니다. 그래서 화면과 API 응답은 저장하지 않고,
// 연결이 끊긴 채 화면을 열었을 때 브라우저 오류 대신 안내 화면을 보여 줄 파일만 저장합니다.
// 감상·소름·로그인 응답을 기기에 남기지 않으므로 다른 회원으로 로그인해도 이전 기록이 보이지 않습니다.
// 아래 파일 목록을 바꾸면 VERSION도 올립니다.

const VERSION = 'v1';
const CACHE = `solum-${VERSION}`;
const OFFLINE = '/offline.html';
const FILES = [OFFLINE, '/css/app.css', '/fonts/PretendardVariable.woff2', '/icons/icon.svg'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(cache => cache.addAll(FILES)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', e => {
  e.waitUntil(caches.keys()
    .then(keys => Promise.all(keys.filter(k => k.startsWith('solum-') && k !== CACHE).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

// 언제나 네트워크를 먼저 쓰므로 배포한 새 화면과 스크립트가 바로 보입니다. 캐시는 연결이 끊겼을 때만 씁니다.
self.addEventListener('fetch', e => {
  const { request } = e;
  if (request.method !== 'GET') return;
  if (request.mode === 'navigate') {
    e.respondWith(fetch(request).catch(() => caches.match(OFFLINE)));
    return;
  }
  const url = new URL(request.url);
  if (url.origin === location.origin && FILES.includes(url.pathname)) {
    e.respondWith(fetch(request).catch(() => caches.match(url.pathname)));
  }
});
