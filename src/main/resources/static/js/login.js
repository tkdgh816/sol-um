import { api, authApi, backFromLogin, currentMember, returnTo, tokens } from './api.js';

const page = document.body.dataset.page;
const $ = id => document.getElementById(id);
const leave = () => location.replace(returnTo());
const fail = message => {
  $('error').textContent = message;
  $('error').hidden = false;
};

/** 외부 로그인을 마치고 돌아온 화면입니다. 티켓을 토큰으로 바꿉니다. */
async function done() {
  try {
    const result = await authApi('login');
    if (result.nicknameRequired) {
      location.replace('/nickname');
      return;
    }
    tokens.save(result.tokens);
    leave();
  } catch {
    location.replace('/login?failed');
  }
}

async function login() {
  $('back').href = backFromLogin();
  if (await currentMember().catch(() => null)) leave();
}

async function nickname() {
  const me = await currentMember().catch(() => null);
  $('title').textContent = me ? '닉네임 바꾸기' : '닉네임을 정해 주세요';
  $('submit').textContent = me ? '바꾸기' : '시작하기';
  $('cancel').textContent = me ? '돌아가기' : '그만두기';
  $('nickname').value = me?.nickname ?? '';
  $('form').hidden = false;
  $('withdraw').hidden = !me;
  $('withdraw-button').addEventListener('click', async () => {
    if (!confirm('탈퇴하면 남긴 소름과 감상, 공감이 모두 삭제되고 되돌릴 수 없어요')) return;
    try {
      await api('DELETE', '/api/me', undefined, me.id);
      tokens.clear();
      location.assign('/');
    } catch (error) {
      fail(error.message);
    }
  });
  $('cancel').addEventListener('click', async () => {
    if (!me) await authApi('cancel').catch(() => {});
    me ? location.assign('/') : leave();
  });
  $('form').addEventListener('submit', async e => {
    e.preventDefault();
    $('submit').disabled = true;
    try {
      if (me) {
        await api('PATCH', '/api/me', { nickname: $('nickname').value }, me.id);
        location.assign('/');
      } else {
        tokens.save(await authApi('signup', { nickname: $('nickname').value }));
        leave();
      }
    } catch (error) {
      // 닉네임을 정할 수 있는 시간이 지났거나 로그인이 풀렸습니다.
      if (error.status === 401) location.replace('/login');
      else fail(error.message);
      $('submit').disabled = false;
    }
  });
}

({ done, login, nickname })[page]();
