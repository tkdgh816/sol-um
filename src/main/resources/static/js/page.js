import { currentMember, goLogin, logout, showAccount } from './api.js';
import { leave } from './pending.js';

// 감상실이 아닌 화면에 왔으므로 로그인 전 소름을 버립니다.
leave();
addEventListener('pageshow', e => e.persisted && leave());

const render = async () => showAccount(await currentMember(), goLogin, async () => {
  await logout();
  location.reload();
});
render();
