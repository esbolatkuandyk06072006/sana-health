import React, { useCallback, useEffect, useRef, useState } from 'react';
import { HelpCircle, Sparkles, X } from 'lucide-react';

export type BaymaxLang = 'ru' | 'kk' | 'en';

export type BaymaxSection =
  | 'home'
  | 'doctors'
  | 'emr'
  | 'settings'
  | 'doctor_workspace'
  | 'admin';

export interface BaymaxMascotProps {
  /** Current active tab id from App.jsx */
  tab: string;
  /** Current authenticated user role, if any */
  userRole?: string | null;
  /** Current UI language ('ru' | 'kk' | 'en') */
  lang?: string;
  /** Whether Baymax should be hidden (SplashScreen, AuthScreen, Baymax AI tab, etc.) */
  hidden?: boolean;
  /** Callback to navigate to Baymax AI screen */
  onOpenAi: () => void;
}

const AUTO_HIDE_MS = 6000;
const CELEBRATE_NAV_MS = 280;
const TYPEWRITER_CHAR_MS = 24;

const BAYMAX_COPY: Record<
  BaymaxLang,
  {
    name: string;
    cta: string;
    helpAria: string;
    closeAria: string;
    mascotAria: string;
    hints: Record<BaymaxSection, string>;
  }
> = {
  ru: {
    name: 'Бэймакс AI',
    cta: 'Открыть Бэймакс AI',
    helpAria: 'Показать подсказку Бэймакса',
    closeAria: 'Закрыть подсказку',
    mascotAria: 'Открыть помощника Бэймакс AI',
    hints: {
      home: 'Привет! Я Бэймакс 🩺 Нажми на меня — разберём симптомы и подберём врача!',
      doctors: 'Выбирай специалиста по рейтингу или фильтру — ближайший слот виден сразу!',
      emr: 'Здесь твои аллергии, анализы и PDF с QR-кодом. Я всегда учитываю их в советах!',
      settings: 'Тут можно настроить 2FA, переключить тему или язык интерфейса.',
      doctor_workspace: 'Управляйте живой очередью здесь — при выписке рецепта я проверю аллергии!',
      admin: 'Здесь статистика клиники, врачи и проверка подлинности QR-документов.',
    },
  },
  kk: {
    name: 'Бэймакс AI',
    cta: 'Бэймакс AI ашу',
    helpAria: 'Бэймакс кеңесін көрсету',
    closeAria: 'Кеңесті жабу',
    mascotAria: 'Бэймакс AI көмекшісін ашу',
    hints: {
      home: 'Сәлем! Мен Бэймакс 🩺 Маған басыңыз — симптомдарды талдап, дәрігер таңдаймыз!',
      doctors: 'Маманды рейтинг немесе сүзгі бойынша таңдаңыз — жақын слот бірден көрінеді!',
      emr: 'Мұнда аллергиялар, талдаулар және QR-кодты PDF бар. Кеңес бергенде оларды ескеремін!',
      settings: 'Мұнда 2FA баптап, тақырып пен интерфейс тілін ауыстыруға болады.',
      doctor_workspace: 'Тірі кезекті осы жерден басқарыңыз — рецепт жазғанда аллергияны тексеремін!',
      admin: 'Мұнда клиника статистикасы, дәрігерлер және QR-құжаттарды тексеру бар.',
    },
  },
  en: {
    name: 'Baymax AI',
    cta: 'Open Baymax AI',
    helpAria: 'Show Baymax tip',
    closeAria: 'Dismiss tip',
    mascotAria: 'Open Baymax AI assistant',
    hints: {
      home: "Hi! I'm Baymax 🩺 Tap me — I'll analyze your symptoms and match a doctor!",
      doctors: 'Pick a specialist by rating or filter — the nearest slot is shown right away!',
      emr: 'Your allergies, lab results & QR PDFs live here. I always factor them into my advice!',
      settings: 'Manage 2FA security, theme, or interface language right here.',
      doctor_workspace: "Manage the live queue here — I'll check for allergies whenever you prescribe!",
      admin: 'Clinic analytics, doctor management, and QR document verification are all here.',
    },
  },
};

function resolveSection(tab: string, userRole?: string | null): BaymaxSection {
  if (tab === 'admin') return 'admin';
  if (tab === 'reception' || tab === 'prescriptions') return 'doctor_workspace';
  if (tab === 'queue') {
    return userRole === 'ADMIN' ? 'admin' : 'doctor_workspace';
  }
  if (tab === 'doctors') return 'doctors';
  if (tab === 'emr') return 'emr';
  if (tab === 'settings') return 'settings';
  return 'home';
}

export interface BaymaxAvatarSvgProps {
  /** Animates the separate talking mouth (baymax-talk keyframes) while Baymax speaks */
  isTalking?: boolean;
  /** Happy jump + curved eyes + sparkles when clicked */
  isCelebrating?: boolean;
  /** Optional custom className for inline mini-avatar usage */
  className?: string;
}

/**
 * Pure vector SVG cartoon Baymax medical assistant:
 * - Plump white marshmallow chibi body & round head
 * - White medical cap with turquoise #0D9488 cross
 * - Big expressive glossy blinking eyes + rosy cheeks + mini stethoscope
 * - Separate animated mouth: moves through smile / half-open / open-oval phases via
 *   CSS/SVG `baymax-talk` keyframes while speaking, then rests in a warm smile.
 */
export function BaymaxAvatarSvg({
  isTalking = false,
  isCelebrating = false,
  className = 'sana-mascot-svg',
}: BaymaxAvatarSvgProps) {
  const uid = React.useId().replace(/:/g, '');

  return (
    <svg
      className={`${className} ${isTalking ? 'baymax-is-talking' : ''}`}
      viewBox="0 0 112 116"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <defs>
        <radialGradient id={`bmBody-${uid}`} cx="38%" cy="28%" r="72%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="68%" stopColor="#F4FBF9" />
          <stop offset="100%" stopColor="#DCEEEB" />
        </radialGradient>

        <radialGradient id={`bmHead-${uid}`} cx="36%" cy="26%" r="72%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="72%" stopColor="#F5FCFA" />
          <stop offset="100%" stopColor="#DFEFEA" />
        </radialGradient>

        <linearGradient id={`bmCap-${uid}`} x1="34" y1="7" x2="78" y2="30" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="100%" stopColor="#E6F4F1" />
        </linearGradient>

        <radialGradient id={`bmBlush-${uid}`} cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#FB7185" stopOpacity="0.60" />
          <stop offset="100%" stopColor="#FDA4AF" stopOpacity="0" />
        </radialGradient>

        <radialGradient id={`bmShadow-${uid}`} cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#0D9488" stopOpacity="0.34" />
          <stop offset="60%" stopColor="#0D9488" stopOpacity="0.12" />
          <stop offset="100%" stopColor="#0D9488" stopOpacity="0" />
        </radialGradient>

        <linearGradient id={`bmChest-${uid}`} x1="50" y1="81" x2="62" y2="93" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#E2F6F3" />
          <stop offset="100%" stopColor="#0D9488" />
        </linearGradient>
      </defs>

      {/* Soft ground shadow synced with floating */}
      <ellipse
        className="sana-mascot-floor-shadow"
        cx="56"
        cy="108"
        rx="28"
        ry="5.5"
        fill={`url(#bmShadow-${uid})`}
      />

      {/* Joy sparkles when clicked */}
      {isCelebrating && (
        <g className="sana-mascot-sparkles">
          <path
            d="M16 24L18.2 18.8L23.4 16.6L18.2 14.4L16 9.2L13.8 14.4L8.6 16.6L13.8 18.8L16 24Z"
            fill="#14B8A6"
          />
          <path
            d="M96 22L97.7 18L101.7 16.3L97.7 14.6L96 10.6L94.3 14.6L90.3 16.3L94.3 18L96 22Z"
            fill="#38BDF8"
          />
          <circle cx="94" cy="40" r="3" fill="#F472B6" />
          <circle cx="18" cy="44" r="2.6" fill="#14B8A6" />
        </g>
      )}

      {/* Floating Baymax body */}
      <g className="sana-mascot-float">
        {/* Stubby feet */}
        <ellipse cx="42" cy="96" rx="8.5" ry="5.5" fill="#E6F4F1" stroke="#B7DDD7" strokeWidth="1.4" />
        <ellipse cx="70" cy="96" rx="8.5" ry="5.5" fill="#E6F4F1" stroke="#B7DDD7" strokeWidth="1.4" />

        {/* Left arm (gently gestures while talking) */}
        <g className={`sana-mascot-arm-left ${isTalking || isCelebrating ? 'is-waving' : ''}`}>
          <path
            d="M25 69C16.5 67.5 13 76 17.5 83.2C20.6 88.2 27.6 87 30.2 81.4"
            fill={`url(#bmBody-${uid})`}
            stroke="#B7DDD7"
            strokeWidth="1.6"
            strokeLinecap="round"
          />
        </g>

        {/* Right arm */}
        <g className={`sana-mascot-arm-right ${isCelebrating ? 'is-waving' : ''}`}>
          <path
            d="M87 69C95.5 67.5 99 76 94.5 83.2C91.4 88.2 84.4 87 81.8 81.4"
            fill={`url(#bmBody-${uid})`}
            stroke="#B7DDD7"
            strokeWidth="1.6"
            strokeLinecap="round"
          />
        </g>

        {/* Plump Baymax marshmallow torso */}
        <path
          d="M25 74C25 57.5 38 49 56 49C74 49 87 57.5 87 74C87 90.2 74.5 99 56 99C37.5 99 25 90.2 25 74Z"
          fill={`url(#bmBody-${uid})`}
          stroke="#B7DDD7"
          strokeWidth="1.7"
        />

        {/* Soft belly highlight */}
        <ellipse cx="43" cy="68" rx="9" ry="13" transform="rotate(-18 43 68)" fill="#FFFFFF" opacity="0.65" />

        {/* Doctor coat lapel */}
        <path
          d="M44 63.5L56 76L68 63.5"
          stroke="#CBE6E1"
          strokeWidth="1.5"
          strokeLinecap="round"
          strokeLinejoin="round"
        />

        {/* Mini stethoscope */}
        <g className="sana-mascot-stethoscope">
          <path
            d="M36.5 61C34.5 72.5 41.5 83 51.5 84.8C56.5 85.7 61.8 84.5 66.2 81.4C73.2 76.4 76.8 68.5 75.2 61"
            stroke="#0D9488"
            strokeWidth="3.2"
            strokeLinecap="round"
            fill="none"
          />
          <path
            d="M36.5 61C34.5 72.5 41.5 83 51.5 84.8C56.5 85.7 61.8 84.5 66.2 81.4C73.2 76.4 76.8 68.5 75.2 61"
            stroke="#5EEAD4"
            strokeWidth="1"
            strokeLinecap="round"
            strokeDasharray="18 42"
            opacity="0.7"
            fill="none"
          />
          <circle cx="36.6" cy="60.5" r="2.2" fill="#0F766E" />
          <circle cx="75.2" cy="60.5" r="2.2" fill="#0F766E" />
          <path d="M56 85.2V88.2" stroke="#0D9488" strokeWidth="2.8" strokeLinecap="round" />
          <circle cx="56" cy="87.5" r="6.2" fill="#0D9488" />
          <circle cx="56" cy="87.5" r="4.1" fill={`url(#bmChest-${uid})`} />
          <circle cx="54.4" cy="85.8" r="1.35" fill="#FFFFFF" opacity="0.9" />
        </g>

        {/* Head group */}
        <g className={`sana-mascot-head ${isTalking ? 'baymax-head-talking' : ''}`}>
          {/* Cute round ear pods */}
          <rect x="20.5" y="38" width="7.5" height="14" rx="3.75" fill="#E6F4F1" stroke="#0D9488" strokeWidth="1.6" />
          <rect x="84" y="38" width="7.5" height="14" rx="3.75" fill="#E6F4F1" stroke="#0D9488" strokeWidth="1.6" />
          <circle cx="24.2" cy="45" r="1.6" fill="#14B8A6" />
          <circle cx="87.8" cy="45" r="1.6" fill="#14B8A6" />

          {/* Round Baymax head */}
          <rect
            x="25"
            y="22"
            width="62"
            height="46"
            rx="23"
            fill={`url(#bmHead-${uid})`}
            stroke="#B7DDD7"
            strokeWidth="1.7"
          />

          {/* Forehead highlight */}
          <ellipse cx="42" cy="31" rx="10" ry="4.5" transform="rotate(-12 42 31)" fill="#FFFFFF" opacity="0.84" />

          {/* Subtle face contour */}
          <rect
            x="30.5"
            y="30"
            width="51"
            height="32.5"
            rx="16"
            fill="#FFFFFF"
            fillOpacity="0.60"
            stroke="#E2F2EF"
            strokeWidth="1"
          />

          {/* Rosy cheeks */}
          <ellipse cx="36.5" cy="51.5" rx="6.2" ry="3.8" fill={`url(#bmBlush-${uid})`} />
          <ellipse cx="75.5" cy="51.5" rx="6.2" ry="3.8" fill={`url(#bmBlush-${uid})`} />

          {/* Eyes */}
          {isCelebrating ? (
            <g className="sana-mascot-happy-eyes">
              <path d="M38.5 45.5C40.2 41.3 45.8 41.3 47.5 45.5" stroke="#0F172A" strokeWidth="3" strokeLinecap="round" />
              <path d="M64.5 45.5C66.2 41.3 71.8 41.3 73.5 45.5" stroke="#0F172A" strokeWidth="3" strokeLinecap="round" />
            </g>
          ) : (
            <g className="sana-mascot-eyes">
              <g className="sana-mascot-eye">
                <ellipse cx="43.5" cy="44.2" rx="5.2" ry="6.0" fill="#0F172A" />
                <ellipse cx="43.8" cy="47.2" rx="3.1" ry="1.8" fill="#0D9488" opacity="0.55" />
                <circle cx="41.6" cy="41.6" r="2.15" fill="#FFFFFF" />
                <circle cx="45.6" cy="46.3" r="0.95" fill="#FFFFFF" opacity="0.9" />
              </g>
              <g className="sana-mascot-eye">
                <ellipse cx="68.5" cy="44.2" rx="5.2" ry="6.0" fill="#0F172A" />
                <ellipse cx="68.8" cy="47.2" rx="3.1" ry="1.8" fill="#0D9488" opacity="0.55" />
                <circle cx="66.6" cy="41.6" r="2.15" fill="#FFFFFF" />
                <circle cx="70.6" cy="46.3" r="0.95" fill="#FFFFFF" opacity="0.9" />
              </g>
            </g>
          )}

          {/* SEPARATE ANIMATED MOUTH — moves through open-oval / half-open / smile phases while talking */}
          <g className="baymax-mouth-group" data-talking={isTalking ? 'true' : 'false'}>
            {isCelebrating ? (
              <path
                d="M49.2 52C51.2 58.2 60.8 58.2 62.8 52Z"
                fill="#FB7185"
                stroke="#0F172A"
                strokeWidth="2"
                strokeLinejoin="round"
              />
            ) : isTalking ? (
              <g className="baymax-mouth-talking">
                {/* Phase A: expressive open oval mouth */}
                <g className="baymax-mouth-phase-open">
                  <ellipse cx="56" cy="54.2" rx="4.7" ry="4.1" fill="#0F172A" />
                  <ellipse cx="56" cy="56.3" rx="2.9" ry="1.6" fill="#FB7185" />
                  <rect x="53.1" y="51.2" width="5.8" height="1.5" rx="0.75" fill="#FFFFFF" />
                </g>
                {/* Phase B: cute half-open D-smile */}
                <g className="baymax-mouth-phase-mid">
                  <path
                    d="M50.3 52.8H61.7C61.2 56.8 50.8 56.8 50.3 52.8Z"
                    fill="#0F172A"
                    stroke="#0F172A"
                    strokeWidth="1.2"
                    strokeLinejoin="round"
                  />
                  <ellipse cx="56" cy="55.3" rx="2.6" ry="1.1" fill="#FB7185" />
                </g>
                {/* Phase C: gentle smile transition */}
                <g className="baymax-mouth-phase-smile">
                  <path
                    d="M50.2 53.5C52.5 56.5 59.5 56.5 61.8 53.5"
                    stroke="#0F172A"
                    strokeWidth="2.3"
                    strokeLinecap="round"
                  />
                </g>
              </g>
            ) : (
              /* Resting warm Baymax smile */
              <path
                className="baymax-mouth-idle"
                d="M50.2 53.2C52.5 56.5 59.5 56.5 61.8 53.2"
                stroke="#0F172A"
                strokeWidth="2.3"
                strokeLinecap="round"
              />
            )}
          </g>

          {/* White medical cap with #0D9488 turquoise plus */}
          <g className="sana-mascot-cap">
            <path
              d="M36.5 23.5L40.5 11.5C41.4 8.9 43.8 7.2 46.6 7.2H65.4C68.2 7.2 70.6 8.9 71.5 11.5L75.5 23.5C68.6 21.4 43.4 21.4 36.5 23.5Z"
              fill={`url(#bmCap-${uid})`}
              stroke="#B7DDD7"
              strokeWidth="1.6"
              strokeLinejoin="round"
            />
            <path
              d="M37.5 22.8C45.2 20.6 66.8 20.6 74.5 22.8"
              stroke="#0D9488"
              strokeWidth="2.1"
              strokeLinecap="round"
              opacity="0.88"
            />
            <rect x="53.6" y="10.4" width="4.8" height="10.4" rx="1.6" fill="#0D9488" />
            <rect x="50.8" y="13.2" width="10.4" height="4.8" rx="1.6" fill="#0D9488" />
          </g>
        </g>
      </g>
    </svg>
  );
}

export function BaymaxMascot({
  tab,
  userRole,
  lang = 'ru',
  hidden = false,
  onOpenAi,
}: BaymaxMascotProps) {
  const safeLang: BaymaxLang = lang === 'kk' || lang === 'en' ? lang : 'ru';
  const copy = BAYMAX_COPY[safeLang];
  const section = resolveSection(tab, userRole);
  const fullMessage = copy.hints[section];

  const [bubbleVisible, setBubbleVisible] = useState(false);
  const [typedText, setTypedText] = useState('');
  const [isTyping, setIsTyping] = useState(false);
  const [isCelebrating, setIsCelebrating] = useState(false);

  const hideTimerRef = useRef<number | null>(null);
  const typeTimerRef = useRef<number | null>(null);
  const navTimerRef = useRef<number | null>(null);
  const isHoveredRef = useRef(false);
  const dismissedByCloseRef = useRef(false);

  const clearHideTimer = useCallback(() => {
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
  }, []);

  const clearTypeTimer = useCallback(() => {
    if (typeTimerRef.current !== null) {
      window.clearInterval(typeTimerRef.current);
      typeTimerRef.current = null;
    }
  }, []);

  const scheduleAutoHide = useCallback(() => {
    clearHideTimer();
    hideTimerRef.current = window.setTimeout(() => {
      if (!isHoveredRef.current) {
        setBubbleVisible(false);
      }
    }, AUTO_HIDE_MS);
  }, [clearHideTimer]);

  const startSpeaking = useCallback(
    (textToSpeak: string) => {
      dismissedByCloseRef.current = false;
      clearHideTimer();
      clearTypeTimer();

      setBubbleVisible(true);
      setTypedText('');
      setIsTyping(true);

      const chars = Array.from(textToSpeak);
      let idx = 0;

      typeTimerRef.current = window.setInterval(() => {
        idx += 1;
        setTypedText(chars.slice(0, idx).join(''));
        if (idx >= chars.length) {
          clearTypeTimer();
          setIsTyping(false);
          scheduleAutoHide();
        }
      }, TYPEWRITER_CHAR_MS);
    },
    [clearHideTimer, clearTypeTimer, scheduleAutoHide]
  );

  // Trigger Baymax speech bubble + typewriter + mouth animation on tab/role/lang change
  useEffect(() => {
    if (hidden) {
      clearHideTimer();
      clearTypeTimer();
      setBubbleVisible(false);
      setIsTyping(false);
      setIsCelebrating(false);
      return;
    }
    startSpeaking(fullMessage);
    return () => {
      clearHideTimer();
      clearTypeTimer();
    };
  }, [fullMessage, hidden, startSpeaking, clearHideTimer, clearTypeTimer]);

  useEffect(() => {
    return () => {
      clearHideTimer();
      clearTypeTimer();
      if (navTimerRef.current !== null) {
        window.clearTimeout(navTimerRef.current);
      }
    };
  }, [clearHideTimer, clearTypeTimer]);

  const handleCloseBubble = (e: React.MouseEvent) => {
    e.stopPropagation();
    dismissedByCloseRef.current = true;
    clearHideTimer();
    clearTypeTimer();
    setIsTyping(false);
    setBubbleVisible(false);
  };

  const handleBaymaxClick = () => {
    if (isCelebrating) return;
    clearHideTimer();
    clearTypeTimer();
    setIsTyping(false);
    setIsCelebrating(true);
    setBubbleVisible(false);

    navTimerRef.current = window.setTimeout(() => {
      setIsCelebrating(false);
      onOpenAi();
    }, CELEBRATE_NAV_MS);
  };

  const handleMouseEnterMascot = () => {
    isHoveredRef.current = true;
    clearHideTimer();
    if (!bubbleVisible && !dismissedByCloseRef.current) {
      startSpeaking(fullMessage);
    }
  };

  const handleMouseEnterBubble = () => {
    isHoveredRef.current = true;
    clearHideTimer();
  };

  const handleMouseLeaveRoot = () => {
    isHoveredRef.current = false;
    dismissedByCloseRef.current = false;
    if (bubbleVisible && !isTyping) {
      scheduleAutoHide();
    }
  };

  const handleHelpClick = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (bubbleVisible) {
      handleCloseBubble(e);
    } else {
      startSpeaking(fullMessage);
    }
  };

  if (hidden) return null;

  return (
    <div
      className="sana-mascot-root"
      onMouseLeave={handleMouseLeaveRoot}
      data-testid="baymax-mascot"
    >
      {/* Contextual Speech Bubble with Typewriter Effect */}
      <div
        className={`sana-speech-bubble ${bubbleVisible ? 'is-visible' : 'is-hidden'}`}
        role="status"
        aria-live="polite"
        aria-hidden={!bubbleVisible}
        onMouseEnter={handleMouseEnterBubble}
      >
        <div className="sana-speech-header">
          <span className="sana-speech-badge">
            <span className={`sana-speech-dot ${isTyping ? 'is-speaking' : ''}`} />
            {copy.name}
          </span>
          <button
            type="button"
            className="sana-speech-close"
            onClick={handleCloseBubble}
            aria-label={copy.closeAria}
          >
            <X size={13} strokeWidth={2.4} />
          </button>
        </div>

        <p className="sana-speech-text" data-testid="baymax-speech-text">
          {typedText}
          {isTyping && <span className="baymax-cursor" aria-hidden="true">|</span>}
        </p>

        <button
          type="button"
          className="sana-speech-cta"
          onClick={handleBaymaxClick}
        >
          <Sparkles size={12} />
          <span>{copy.cta}</span>
        </button>

        <span className="sana-speech-tail" aria-hidden="true" />
      </div>

      {/* Baymax trigger + '?' tip button */}
      <div className="sana-mascot-controls">
        <button
          type="button"
          className={`sana-mascot-help-btn ${bubbleVisible ? 'is-active' : ''}`}
          onClick={handleHelpClick}
          aria-label={copy.helpAria}
          title={copy.helpAria}
        >
          <HelpCircle size={13} strokeWidth={2.3} />
        </button>

        <button
          type="button"
          className={`sana-mascot-btn ${isTyping ? 'is-talking' : ''} ${isCelebrating ? 'is-celebrating' : ''}`}
          onClick={handleBaymaxClick}
          onMouseEnter={handleMouseEnterMascot}
          aria-label={copy.mascotAria}
          title={copy.mascotAria}
        >
          <BaymaxAvatarSvg isTalking={isTyping} isCelebrating={isCelebrating} />
        </button>
      </div>
    </div>
  );
}

export default BaymaxMascot;
