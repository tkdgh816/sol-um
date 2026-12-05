const ENDED = 0;
const PLAYING = 1;
const PAUSED = 2;
const BUFFERING = 3;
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
    /** 재생을 시작하기 전에 맞춰 둔 위치입니다. 영상을 다시 불러오는 동안 플레이어는 위치를 0으로 알려 줍니다. */
    this.cued = null;
    this.duration = 0;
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
            this.cued = null;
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

  /**
   * 위치를 옮기는 중이거나 잠깐 버퍼링하는 동안에도 소름을 남길 수 있게 둡니다.
   * 그사이 버튼을 껐다 켜면 재생 위치를 누를 때마다 버튼이 깜박입니다. 남기는 위치는 positionMs가 옮길 곳으로 맞춥니다.
   */
  canMark() {
    return this.ready && !this.failed && [PLAYING, PAUSED, BUFFERING].includes(this.state);
  }

  isPaused() {
    return this.state === PAUSED;
  }

  isPlaying() {
    return this.state === PLAYING;
  }

  isEnded() {
    return this.state === ENDED;
  }

  play() {
    if (!this.ready || this.failed) return;
    this.yt.playVideo();
  }

  pause() {
    if (!this.ready || this.failed) return;
    this.yt.pauseVideo();
  }

  /** 반복의 페이드에 씁니다. 0~100이고, 음소거 중에는 바꾸지 않습니다. iOS에서는 페이지가 볼륨을 바꿀 수 없어 무시됩니다. */
  volume() {
    return this.ready ? this.yt.getVolume() : 100;
  }

  setVolume(value) {
    if (!this.ready || this.yt.isMuted()) return;
    this.yt.setVolume(Math.round(Math.min(100, Math.max(0, value))));
  }

  isMuted() {
    return this.ready && this.yt.isMuted();
  }

  /** 화면의 재생 버튼으로 재생하거나 멈춥니다. */
  toggle() {
    if (!this.ready || this.failed) return;
    if (this.state === PLAYING) this.yt.pauseVideo();
    else this.yt.playVideo();
  }

  positionMs() {
    if (this.cued !== null) return this.cued;
    // 옮기는 중에는 플레이어가 아직 옮기기 전 위치를 알려 줄 수 있으므로 옮길 곳을 씁니다.
    if (this.target !== null) return Math.floor(this.target.seconds * 1000);
    return Math.max(0, Math.floor(this.yt.getCurrentTime() * 1000));
  }

  /** 영상을 다시 불러오는 동안에는 길이가 0으로 나오므로, 마지막으로 안 길이를 씁니다. */
  durationMs() {
    if (!this.ready) return 0;
    this.duration = this.yt.getDuration() * 1000 || this.duration;
    return this.duration;
  }

  /** 재생을 시작하기 전이면 위치만 맞추고, 시작은 사용자에게 맡깁니다. */
  moveTo(ms) {
    if (!this.ready || this.failed) return;
    const seconds = ms / 1000;
    if (NOT_STARTED.includes(this.state)) {
      this.cued = Math.floor(ms);
      this.yt.cueVideoById({ videoId: this.videoId, startSeconds: seconds });
      return;
    }
    this.target = { seconds, at: performance.now() };
    this.yt.seekTo(seconds, true);
    this.onChange();
  }
}
