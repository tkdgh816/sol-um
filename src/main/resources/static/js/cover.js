/** 앨범 커버(YouTube 썸네일)에서 듣는 곳에 칠할 색을 뽑습니다. 썸네일은 CORS를 허용하므로 캔버스로 읽을 수 있습니다. */

const SIZE = { width: 48, height: 27 };
const BINS = 24;
/** 색이 거의 없는 커버(흑백 사진 등)는 기본 색을 그대로 둡니다. 화소당 평균 채도가 이보다 낮으면 무채색으로 봅니다. */
const MIN_CHROMA = 0.08;

const clamp = (value, min, max) => Math.min(max, Math.max(min, value));
const hsl = (h, s, l) => `hsl(${Math.round(h)} ${Math.round(s)}% ${Math.round(l)}%)`;

function load(videoId) {
  return new Promise((resolve, reject) => {
    const image = new Image();
    image.crossOrigin = 'anonymous';
    image.onload = () => resolve(image);
    image.onerror = reject;
    image.src = `https://i.ytimg.com/vi/${encodeURIComponent(videoId)}/mqdefault.jpg`;
  });
}

/** RGB(0~255)를 색상(0~360), 채도와 밝기(0~1)로 바꿉니다. 채도는 색의 진하기(chroma)를 함께 돌려줍니다. */
function toHsl(r, g, b) {
  r /= 255; g /= 255; b /= 255;
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  const chroma = max - min;
  const l = (max + min) / 2;
  if (chroma === 0) return { h: 0, s: 0, l, chroma };
  const s = chroma / (1 - Math.abs(2 * l - 1));
  let h;
  if (max === r) h = ((g - b) / chroma) % 6;
  else if (max === g) h = (b - r) / chroma + 2;
  else h = (r - g) / chroma + 4;
  return { h: (h * 60 + 360) % 360, s, l, chroma };
}

/** 색상환을 칸으로 나눠 진한 색이 가장 많이 모인 칸을 찾고, 그 칸 안의 평균 색상과 채도를 돌려줍니다. */
function dominant(pixels) {
  const bins = Array.from({ length: BINS }, () => ({ weight: 0, x: 0, y: 0, s: 0 }));
  let total = 0;
  for (let i = 0; i < pixels.length; i += 4) {
    const { h, s, chroma } = toHsl(pixels[i], pixels[i + 1], pixels[i + 2]);
    total += chroma;
    if (chroma < 0.12) continue;
    const bin = bins[Math.floor(h / (360 / BINS)) % BINS];
    const angle = h * Math.PI / 180;
    bin.weight += chroma;
    bin.x += Math.cos(angle) * chroma;
    bin.y += Math.sin(angle) * chroma;
    bin.s += s * chroma;
  }
  const count = pixels.length / 4;
  if (total / count < MIN_CHROMA) return [];
  return bins
    .filter(bin => bin.weight > 0)
    .sort((a, b) => b.weight - a.weight)
    .map(bin => ({ h: (Math.atan2(bin.y, bin.x) * 180 / Math.PI + 360) % 360, s: bin.s / bin.weight, weight: bin.weight }));
}

const hueGap = (a, b) => Math.min(Math.abs(a - b), 360 - Math.abs(a - b));

/**
 * 듣는 곳의 바탕, 번지는 빛 두 가지, 재생 막대 색을 CSS 변수 이름과 값으로 돌려줍니다.
 * 커버를 못 읽었거나 색이 거의 없으면 null을 돌려주고, 그때는 기본 색을 씁니다.
 */
export async function coverTone(videoId) {
  if (!videoId) return null;
  try {
    const image = await load(videoId);
    const canvas = document.createElement('canvas');
    canvas.width = SIZE.width;
    canvas.height = SIZE.height;
    const context = canvas.getContext('2d', { willReadFrequently: true });
    context.drawImage(image, 0, 0, SIZE.width, SIZE.height);
    const colors = dominant(context.getImageData(0, 0, SIZE.width, SIZE.height).data);
    if (!colors.length) return null;
    const [main] = colors;
    // 두 번째 빛은 대표색과 충분히 다른 색이 커버에 있으면 그 색을, 없으면 대표색에서 조금 돌린 색을 씁니다.
    const other = colors.find(color => hueGap(color.h, main.h) >= 35 && color.weight >= main.weight * 0.2);
    const second = other ? other.h : (main.h + 40) % 360;
    // 커버가 탁해도 통통 튀게 보이도록 채도는 아래를 받쳐 줍니다.
    const saturation = clamp(main.s * 100, 0, 100);
    return {
      '--hero': hsl(main.h, clamp(saturation * 0.45, 12, 32), 11),
      '--hero-glow': hsl(main.h, clamp(saturation, 60, 88), 40),
      '--hero-glow-2': hsl(second, clamp((other?.s ?? main.s) * 100, 65, 92), 62),
      '--hero-accent': hsl(main.h, clamp(saturation, 75, 96), 66),
    };
  } catch {
    return null;
  }
}
