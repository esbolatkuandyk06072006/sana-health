import React, { useCallback, useEffect, useRef, useState } from 'react';
import { HelpCircle, Sparkles, X } from 'lucide-react';

export type MascotLang = 'ru' | 'kk' | 'en';

export type MascotSection =
  | 'home'
  | 'doctors'
  | 'emr'
  | 'settings'
  | 'doctor_workspace'
  | 'admin';

export interface SanaMascotProps {
  /** Current active tab id from App.jsx */
  tab: string;
  /** Current authenticated user role, if any */
  userRole?: string | null;
  /** Current UI language ('ru' | 'kk' | 'en') */
  lang?: string;
  /** Whether the mascot should be hidden (splash, auth screen, Sana AI tab, etc.) */
  hidden?: boolean;
  /** Callback to navigate to Sana AI screen */
  onOpenAi: () => void;
}

const AUTO_HIDE_MS = 6000;
const CELEBRATE_NAV_MS = 280;

const MASCOT_COPY: Record<
  MascotLang,
  {
    name: string;
    cta: string;
    helpAria: string;
    closeAria: string;
    mascotAria: string;
    hints: Record<MascotSection, string>;
  }
> = {
  ru: {
    name: 'Sana AI',
    cta: 'Открыть Sana AI',
    helpAria: 'Показать подсказку Sana AI',
    closeAria: 'Закрыть подсказку',
    mascotAria: 'Открыть помощника Sana AI',
    hints: {
      home: 'Привет! Я Sana AI 🩺 Нажми на меня — разберём симптомы и подберём врача!',
      doctors: 'Выбирай специалиста по рейтингу или фильтру — ближайший слот виден сразу!',
      emr: 'Здесь твои аллергии, анализы и PDF с QR-кодом. Я всегда учитываю их в советах!',
      settings: 'Тут можно переключить тему, язык или установить Sana как приложение.',
      doctor_workspace: 'Управляйте живой очередью здесь — при выписке рецепта я проверю аллергии!',
      admin: 'Здесь статистика клиники, врачи и проверка подлинности QR-документов.',
    },
  },
  kk: {
    name: 'Sana AI',
    cta: 'Sana AI ашу',
    helpAria: 'Sana AI кеңесін көрсету',
    closeAria: 'Кеңесті жабу',
    mascotAria: 'Sana AI көмекшісін ашу',
    hints: {
      home: 'Сәлем! Мен Sana AI 🩺 Маған басыңыз — симптомдарды талдап, дәрігер таңдаймыз!',
      doctors: 'Маманды рейтинг немесе сүзгі бойынша таңдаңыз — жақын слот бірден көрінеді!',
      emr: 'Мұнда аллергиялар, талдаулар және QR-кодты PDF бар. Кеңес бергенде оларды ескеремін!',
      settings: 'Мұнда тақырыпты, тілді ауыстыруға немесе Sana-ны қосымша ретінде орнатуға болады.',
      doctor_workspace: 'Тірі кезекті осы жерден басқарыңыз — рецепт жазғанда аллергияны тексеремін!',
      admin: 'Мұнда клиника статистикасы, дәрігерлер және QR-құжаттарды тексеру бар.',
    },
  },
  en: {
    name: 'Sana AI',
    cta: 'Open Sana AI',
    helpAria: 'Show Sana AI tip',
    closeAria: 'Dismiss tip',
    mascotAria: 'Open Sana AI assistant',
    hints: {
      home: "Hi! I'm Sana AI 🩺 Tap me — I'll analyze your symptoms and match a doctor!",
      doctors: 'Pick a specialist by rating or filter — the nearest slot is shown right away!',
      emr: 'Your allergies, lab results & QR PDFs live here. I always factor them into my advice!',
      settings: 'Switch theme, language, or install Sana as an app right here.',
      doctor_workspace: "Manage the live queue here — I'll check for allergies whenever you prescribe!",
      admin: 'Clinic analytics, doctor management, and QR document verification are all here.',
    },
  },
};

function resolveSection(tab: string, userRole?: string | null): MascotSection {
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

interface MascotAvatarSvgProps {
  isCelebrating: boolean;
  isTalking: boolean;
}

/**
 * Pure vector SVG chibi/Baymax-inspired mini doctor robot:
 * plump white marshmallow body, medical cap with #0D9488 cross,
 * big shiny animated blinking eyes, rosy blush, warm smile, and mini stethoscope.
 */
function MascotAvatarSvg({ isCelebrating, isTalking }: MascotAvatarSvgProps) {
  return (
    <svg
      className="sana-mascot-svg"
      viewBox="0 0 112 116"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <defs>
        <radialGradient id="sanaBodyGrad" cx="38%" cy="28%" r="72%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="68%" stopColor="#F4FBF9" />
          <stop offset="100%" stopColor="#DCEEEB" />
        </radialGradient>

        <radialGradient id="sanaHeadGrad" cx="36%" cy="26%" r="72%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="72%" stopColor="#F5FCFA" />
          <stop offset="100%" stopColor="#DFEFEA" />
        </radialGradient>

        <linearGradient id="sanaCapGrad" x1="34" y1="7" x2="78" y2="30" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="100%" stopColor="#E6F4F1" />
        </linearGradient>

        <linearGradient id="sanaTealGrad" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#14B8A6" />
          <stop offset="100%" stopColor="#0D9488" />
        </linearGradient>

        <radialGradient id="sanaBlushGrad" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#FB7185" stopOpacity="0.58" />
          <stop offset="100%" stopColor="#FDA4AF" stopOpacity="0" />
        </radialGradient>

        <radialGradient id="sanaFloorShadow" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#0D9488" stopOpacity="0.34" />
          <stop offset="60%" stopColor="#0D9488" stopOpacity="0.12" />
          <stop offset="100%" stopColor="#0D9488" stopOpacity="0" />
        </radialGradient>

        <linearGradient id="sanaChestMetal" x1="50" y1="81" x2="62" y2="93" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#E2F6F3" />
          <stop offset="100%" stopColor="#0D9488" />
        </linearGradient>
      </defs>

      {/* Soft ground glow/shadow synced with floating */}
      <ellipse
        className="sana-mascot-floor-shadow"
        cx="56"
        cy="108"
        rx="28"
        ry="5.5"
        fill="url(#sanaFloorShadow)"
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

      {/* Floating character body */}
      <g className="sana-mascot-float">
        {/* Cute tiny stubby feet */}
        <ellipse cx="42" cy="96" rx="8.5" ry="5.5" fill="#E6F4F1" stroke="#B7DDD7" strokeWidth="1.4" />
        <ellipse cx="70" cy="96" rx="8.5" ry="5.5" fill="#E6F4F1" stroke="#B7DDD7" strokeWidth="1.4" />

        {/* Left stubby arm (gently waves when speaking or celebrating) */}
        <g className={`sana-mascot-arm-left ${isTalking || isCelebrating ? 'is-waving' : ''}`}>
          <path
            d="M25 69C16.5 67.5 13 76 17.5 83.2C20.6 88.2 27.6 87 30.2 81.4"
            fill="url(#sanaBodyGrad)"
            stroke="#B7DDD7"
            strokeWidth="1.6"
            strokeLinecap="round"
          />
        </g>

        {/* Right stubby arm */}
        <g className={`sana-mascot-arm-right ${isCelebrating ? 'is-waving' : ''}`}>
          <path
            d="M87 69C95.5 67.5 99 76 94.5 83.2C91.4 88.2 84.4 87 81.8 81.4"
            fill="url(#sanaBodyGrad)"
            stroke="#B7DDD7"
            strokeWidth="1.6"
            strokeLinecap="round"
          />
        </g>

        {/* Plump chibi Baymax marshmallow torso */}
        <path
          d="M25 74C25 57.5 38 49 56 49C74 49 87 57.5 87 74C87 90.2 74.5 99 56 99C37.5 99 25 90.2 25 74Z"
          fill="url(#sanaBodyGrad)"
          stroke="#B7DDD7"
          strokeWidth="1.7"
        />

        {/* Soft specular belly highlight */}
        <ellipse cx="43" cy="68" rx="9" ry="13" transform="rotate(-18 43 68)" fill="#FFFFFF" opacity="0.65" />

        {/* Cute doctor coat lapel hint */}
        <path
          d="M44 63.5L56 76L68 63.5"
          stroke="#CBE6E1"
          strokeWidth="1.5"
          strokeLinecap="round"
          strokeLinejoin="round"
        />

        {/* Mini stethoscope draped around neck */}
        <g className="sana-mascot-stethoscope">
          {/* Neck tubing */}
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
          {/* Small ear tips near collar */}
          <circle cx="36.6" cy="60.5" r="2.2" fill="#0F766E" />
          <circle cx="75.2" cy="60.5" r="2.2" fill="#0F766E" />
          {/* Drop tube to chestpiece */}
          <path d="M56 85.2V88.2" stroke="#0D9488" strokeWidth="2.8" strokeLinecap="round" />
          {/* Shiny mini chestpiece diaphragm */}
          <circle cx="56" cy="87.5" r="6.2" fill="#0D9488" />
          <circle cx="56" cy="87.5" r="4.1" fill="url(#sanaChestMetal)" />
          <circle cx="54.4" cy="85.8" r="1.35" fill="#FFFFFF" opacity="0.9" />
        </g>

        {/* Head group (tilts on hover/talk/joy) */}
        <g className="sana-mascot-head">
          {/* Cute round robot ear pods */}
          <rect x="20.5" y="38" width="7.5" height="14" rx="3.75" fill="#E6F4F1" stroke="#0D9488" strokeWidth="1.6" />
          <rect x="84" y="38" width="7.5" height="14" rx="3.75" fill="#E6F4F1" stroke="#0D9488" strokeWidth="1.6" />
          <circle cx="24.2" cy="45" r="1.6" fill="#14B8A6" />
          <circle cx="87.8" cy="45" r="1.6" fill="#14B8A6" />

          {/* Round chibi head */}
          <rect
            x="25"
            y="22"
            width="62"
            height="46"
            rx="23"
            fill="url(#sanaHeadGrad)"
            stroke="#B7DDD7"
            strokeWidth="1.7"
          />

          {/* Soft glossy forehead highlight */}
          <ellipse cx="42" cy="31" rx="10" ry="4.5" transform="rotate(-12 42 31)" fill="#FFFFFF" opacity="0.82" />

          {/* Soft inner face visor contour (subtle Baymax/chibi polish) */}
          <rect
            x="30.5"
            y="30"
            width="51"
            height="32.5"
            rx="16"
            fill="#FFFFFF"
            fillOpacity="0.58"
            stroke="#E2F2EF"
            strokeWidth="1"
          />

          {/* Rosy cheeks */}
          <ellipse cx="36.5" cy="51.5" rx="6.2" ry="3.8" fill="url(#sanaBlushGrad)" />
          <ellipse cx="75.5" cy="51.5" rx="6.2" ry="3.8" fill="url(#sanaBlushGrad)" />

          {/* Expressive glossy eyes (blinking every ~3.8s, happy arcs on celebrate) */}
          {isCelebrating ? (
            <g className="sana-mascot-happy-eyes">
              <path
                d="M38.5 46C40.2 41.8 45.8 41.8 47.5 46"
                stroke="#0F172A"
                strokeWidth="3"
                strokeLinecap="round"
              />
              <path
                d="M64.5 46C66.2 41.8 71.8 41.8 73.5 46"
                stroke="#0F172A"
                strokeWidth="3"
                strokeLinecap="round"
              />
            </g>
          ) : (
            <g className="sana-mascot-eyes">
              {/* Left eye */}
              <g className="sana-mascot-eye">
                <ellipse cx="43.5" cy="44.8" rx="5.2" ry="6.1" fill="#0F172A" />
                <ellipse cx="43.8" cy="47.8" rx="3.1" ry="1.9" fill="#0D9488" opacity="0.55" />
                <circle cx="41.6" cy="42.1" r="2.15" fill="#FFFFFF" />
                <circle cx="45.6" cy="46.9" r="0.95" fill="#FFFFFF" opacity="0.9" />
              </g>
              {/* Right eye */}
              <g className="sana-mascot-eye">
                <ellipse cx="68.5" cy="44.8" rx="5.2" ry="6.1" fill="#0F172A" />
                <ellipse cx="68.8" cy="47.8" rx="3.1" ry="1.9" fill="#0D9488" opacity="0.55" />
                <circle cx="66.6" cy="42.1" r="2.15" fill="#FFFFFF" />
                <circle cx="70.6" cy="46.9" r="0.95" fill="#FFFFFF" opacity="0.9" />
              </g>
            </g>
          )}

          {/* Warm friendly smile */}
          {isCelebrating ? (
            <path
              d="M49.5 52.2C51.4 57.6 60.6 57.6 62.5 52.2Z"
              fill="#FB7185"
              stroke="#0F172A"
              strokeWidth="2"
              strokeLinejoin="round"
            />
          ) : (
            <path
              d="M50.5 53.2C52.6 56.4 59.4 56.4 61.5 53.2"
              stroke="#0F172A"
              strokeWidth="2.3"
              strokeLinecap="round"
            />
          )}

          {/* Little white medical cap with #0D9488 cross */}
          <g className="sana-mascot-cap">
            <path
              d="M36.5 23.5L40.5 11.5C41.4 8.9 43.8 7.2 46.6 7.2H65.4C68.2 7.2 70.6 8.9 71.5 11.5L75.5 23.5C68.6 21.4 43.4 21.4 36.5 23.5Z"
              fill="url(#sanaCapGrad)"
              stroke="#B7DDD7"
              strokeWidth="1.6"
              strokeLinejoin="round"
            />
            {/* Cap brim accent */}
            <path
              d="M37.5 22.8C45.2 20.6 66.8 20.6 74.5 22.8"
              stroke="#0D9488"
              strokeWidth="2.1"
              strokeLinecap="round"
              opacity="0.88"
            />
            {/* Turquoise medical plus #0D9488 */}
            <rect x="53.6" y="10.4" width="4.8" height="10.4" rx="1.6" fill="#0D9488" />
            <rect x="50.8" y="13.2" width="10.4" height="4.8" rx="1.6" fill="#0D9488" />
          </g>
        </g>
      </g>
    </svg>
  );
}

export function SanaMascot({
  tab,
  userRole,
  lang = 'ru',
  hidden = false,
  onOpenAi,
}: SanaMascotProps) {
  const safeLang: MascotLang = lang === 'kk' || lang === 'en' ? lang : 'ru';
  const copy = MASCOT_COPY[safeLang];
  const section = resolveSection(tab, userRole);
  const message = copy.hints[section];

  const [bubbleVisible, setBubbleVisible] = useState(false);
  const [bubbleAnimKey, setBubbleAnimKey] = useState(0);
  const [isCelebrating, setIsCelebrating] = useState(false);
  const [isTalkingPulse, setIsTalkingPulse] = useState(false);

  const hideTimerRef = useRef<number | null>(null);
  const talkTimerRef = useRef<number | null>(null);
  const navTimerRef = useRef<number | null>(null);
  const isHoveredRef = useRef(false);
  const dismissedByCloseRef = useRef(false);

  const clearTimers = useCallback(() => {
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
    if (talkTimerRef.current !== null) {
      window.clearTimeout(talkTimerRef.current);
      talkTimerRef.current = null;
    }
  }, []);

  const scheduleAutoHide = useCallback(() => {
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
    }
    hideTimerRef.current = window.setTimeout(() => {
      if (!isHoveredRef.current) {
        setBubbleVisible(false);
      }
    }, AUTO_HIDE_MS);
  }, []);

  const showBubble = useCallback(() => {
    dismissedByCloseRef.current = false;
    setBubbleVisible(true);
    setBubbleAnimKey((k) => k + 1);
    setIsTalkingPulse(true);

    if (talkTimerRef.current !== null) {
      window.clearTimeout(talkTimerRef.current);
    }
    talkTimerRef.current = window.setTimeout(() => {
      setIsTalkingPulse(false);
    }, 680);

    scheduleAutoHide();
  }, [scheduleAutoHide]);

  // Show contextual speech bubble whenever user enters a visible tab/section or changes language
  useEffect(() => {
    if (hidden) {
      clearTimers();
      setBubbleVisible(false);
      setIsCelebrating(false);
      return;
    }
    showBubble();
    return () => {
      clearTimers();
    };
  }, [tab, userRole, safeLang, hidden, showBubble, clearTimers]);

  // Clean up navigation timer on unmount
  useEffect(() => {
    return () => {
      clearTimers();
      if (navTimerRef.current !== null) {
        window.clearTimeout(navTimerRef.current);
      }
    };
  }, [clearTimers]);

  const handleCloseBubble = (e: React.MouseEvent) => {
    e.stopPropagation();
    dismissedByCloseRef.current = true;
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
    setBubbleVisible(false);
  };

  const handleMascotOrCtaClick = () => {
    if (isCelebrating) return;
    clearTimers();
    setIsCelebrating(true);
    setBubbleVisible(false);

    navTimerRef.current = window.setTimeout(() => {
      setIsCelebrating(false);
      onOpenAi();
    }, CELEBRATE_NAV_MS);
  };

  const handleMouseEnterMascot = () => {
    isHoveredRef.current = true;
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
    if (!bubbleVisible && !dismissedByCloseRef.current) {
      showBubble();
    }
  };

  const handleMouseEnterBubble = () => {
    isHoveredRef.current = true;
    if (hideTimerRef.current !== null) {
      window.clearTimeout(hideTimerRef.current);
      hideTimerRef.current = null;
    }
  };

  const handleMouseLeaveRoot = () => {
    isHoveredRef.current = false;
    dismissedByCloseRef.current = false;
    if (bubbleVisible) {
      scheduleAutoHide();
    }
  };

  const handleHelpClick = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (bubbleVisible) {
      handleCloseBubble(e);
    } else {
      showBubble();
    }
  };

  if (hidden) return null;

  return (
    <div
      className="sana-mascot-root"
      onMouseLeave={handleMouseLeaveRoot}
      data-testid="sana-mascot"
    >
      {/* Contextual Cartoon Speech Bubble */}
      <div
        className={`sana-speech-bubble ${bubbleVisible ? 'is-visible' : 'is-hidden'}`}
        role="status"
        aria-live="polite"
        aria-hidden={!bubbleVisible}
        onMouseEnter={handleMouseEnterBubble}
      >
        <div className="sana-speech-header">
          <span className="sana-speech-badge">
            <span className="sana-speech-dot" />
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

        <p key={`${section}-${safeLang}-${bubbleAnimKey}`} className="sana-speech-text">
          {message}
        </p>

        <button
          type="button"
          className="sana-speech-cta"
          onClick={handleMascotOrCtaClick}
        >
          <Sparkles size={12} />
          <span>{copy.cta}</span>
        </button>

        {/* Speech bubble pointer tail */}
        <span className="sana-speech-tail" aria-hidden="true" />
      </div>

      {/* Mascot trigger + small '?' re-open tip button */}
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
          className={`sana-mascot-btn ${isTalkingPulse ? 'is-talking' : ''} ${isCelebrating ? 'is-celebrating' : ''}`}
          onClick={handleMascotOrCtaClick}
          onMouseEnter={handleMouseEnterMascot}
          aria-label={copy.mascotAria}
          title={copy.mascotAria}
        >
          <MascotAvatarSvg isCelebrating={isCelebrating} isTalking={isTalkingPulse} />
        </button>
      </div>
    </div>
  );
}

export default SanaMascot;
