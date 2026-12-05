// 홈 화면에 추가할 수 있게 서비스 워커를 등록합니다. 등록하지 못해도 화면은 그대로 씁니다.
if ('serviceWorker' in navigator) {
  addEventListener('load', () => navigator.serviceWorker.register('/sw.js').catch(() => {}));
}
