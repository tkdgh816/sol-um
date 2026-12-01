const PLAYING = 1;
const PAUSED = 2;
const NOT_STARTED = [-1, 5];

/** YouTube 플레이어의 상태를 ‘소름을 남길 수 있는가’로 바꿉니다. */
export class RoomPlayer {
  constructor({ videoId, onReady, onChange, onMove, onError }) {
    this.onReady = onReady;
    this.videoId = videoId;
    this.onChange = onChange;
    this.onMove = onMove;
    this.onError = onError;
    this.state = -1;
    this.ready = false;
    this.failed = false;
    this.target = null;
    this.last = null;
    window.onYouTubeIframeAPIReady = () => this.create();
    const script = document.createElement('script');
    script.src = 'https://www.youtube.com/iframe_api';
    script.onerror = () => this.fail();
    document.head.append(script);
  }

  create() {
    this.yt = new YT.Player('player', {
      videoId: this.videoId,
      playerVars: { playsinline: 1, rel: 0, origin: location.origin },
      events: {
        onReady: () => {
          this.ready = true;
          setInterval(() => this.watch(), 100);
          this.onReady();
          this.onChange();
        },
        onStateChange: e => {
          this.state = e.data;
          if (e.data === PLAYING) {
            this.failed = false;
            this.onMove();
          }
          this.watch();
          this.onChange();
        },
        onError: () => this.fail(),
      },
    });
  }

  fail() {
    this.failed = true;
    this.onError();
    this.onChange();
  }

  /** 플레이어 자체 조작으로 위치를 옮긴 경우까지 찾습니다. */
  watch() {
    if (!this.ready) return;
    const now = performance.now();
    const seconds = this.yt.getCurrentTime();
    if (this.target !== null) {
      const settled = (this.state === PLAYING || this.state === PAUSED) && Math.abs(seconds - this.target.seconds) < 1.5;
      if (settled || now - this.target.at > 5000) {
        this.target = null;
        this.onMove();
        this.onChange();
      }
    } else if (this.last && this.last.state === this.state) {
      const moved = this.state === PAUSED ? Math.abs(seconds - this.last.seconds) > 0.05
        : this.state === PLAYING && Math.abs(seconds - this.last.seconds - (now - this.last.at) / 1000 * this.yt.getPlaybackRate()) > 1;
      if (moved) this.onMove();
    }
    this.last = { at: now, seconds, state: this.state };
  }

  canMark() {
    return this.ready && !this.failed && this.target === null && (this.state === PLAYING || this.state === PAUSED);
  }

  isPaused() {
    return this.state === PAUSED;
  }

  positionMs() {
    return Math.max(0, Math.floor(this.yt.getCurrentTime() * 1000));
  }

  durationMs() {
    return this.ready ? this.yt.getDuration() * 1000 : 0;
  }

  /** 재생을 시작하기 전이면 위치만 맞추고, 시작은 사용자에게 맡깁니다. */
  moveTo(ms) {
    if (!this.ready || this.failed) return;
    const seconds = ms / 1000;
    if (NOT_STARTED.includes(this.state)) {
      this.yt.cueVideoById({ videoId: this.videoId, startSeconds: seconds });
      return;
    }
    this.target = { seconds, at: performance.now() };
    this.yt.seekTo(seconds, true);
    this.onChange();
  }
}
