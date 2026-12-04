import { toast } from './api.js';

// 곡 찾기 갈래별 화면입니다. 목록 끝이 보이면 다음 쪽을 이어 붙입니다. 버튼은 자동으로 불러오지 못할 때 직접 누르는 용도입니다.
const list = document.getElementById('results');
const more = document.getElementById('more');
let loading = false;

const sync = () => { more.hidden = !list.dataset.next; };

async function next() {
  const url = list.dataset.next;
  if (!url || loading) return;
  loading = true;
  more.disabled = true;
  try {
    const response = await fetch(url);
    if (!response.ok) throw new Error();
    const page = new DOMParser().parseFromString(await response.text(), 'text/html').getElementById('results');
    list.append(...page.children);
    list.dataset.next = page.dataset.next ?? '';
  } catch {
    toast('다음 결과를 불러오지 못했어요. 더 보기를 눌러 다시 시도해 주세요');
    observer.disconnect();
  } finally {
    loading = false;
    more.disabled = false;
    sync();
  }
  // 한 쪽을 붙인 뒤에도 끝이 화면 안에 있으면 바로 다음 쪽을 부릅니다.
  if (list.dataset.next && more.getBoundingClientRect().top < innerHeight) next();
}

const observer = new IntersectionObserver(entries => entries.some(e => e.isIntersecting) && next(), { rootMargin: '400px 0px' });
more.addEventListener('click', () => {
  observer.observe(more);
  next();
});
sync();
observer.observe(more);
