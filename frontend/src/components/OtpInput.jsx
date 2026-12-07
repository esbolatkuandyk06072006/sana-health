import React, { useEffect, useRef } from 'react';

/**
 * 6-cell OTP Input with:
 * - auto-focus advance on digit entry
 * - Backspace navigation to previous cell
 * - Left/Right arrow navigation
 * - Clipboard paste of full 6-digit codes
 * - Text selection & mobile numeric keypad support
 */
export function OtpInput({ value = '', onChange, onComplete, disabled = false, autoFocus = false, hasError = false }) {
  const inputsRef = useRef([]);
  const digits = Array.from({ length: 6 }, (_, i) => value[i] || '');

  useEffect(() => {
    if (autoFocus && inputsRef.current[0]) {
      inputsRef.current[0].focus();
    }
  }, [autoFocus]);

  const emit = (nextDigits) => {
    const joined = nextDigits.join('').slice(0, 6);
    onChange(joined);
    if (joined.length === 6 && onComplete) {
      onComplete(joined);
    }
  };

  const handleChange = (index, raw) => {
    const cleaned = raw.replace(/\D/g, '');
    if (!cleaned) {
      const next = [...digits];
      next[index] = '';
      emit(next);
      return;
    }

    const next = [...digits];
    if (cleaned.length > 1) {
      // Handle multi-char input (e.g. iOS SMS / autofill)
      for (let i = 0; i < cleaned.length && index + i < 6; i++) {
        next[index + i] = cleaned[i];
      }
      const focusIdx = Math.min(index + cleaned.length, 5);
      inputsRef.current[focusIdx]?.focus();
      emit(next);
      return;
    }

    next[index] = cleaned;
    emit(next);
    if (index < 5) {
      inputsRef.current[index + 1]?.focus();
    }
  };

  const handleKeyDown = (index, e) => {
    if (e.key === 'Backspace') {
      e.preventDefault();
      const next = [...digits];
      if (next[index]) {
        next[index] = '';
        emit(next);
      } else if (index > 0) {
        next[index - 1] = '';
        emit(next);
        inputsRef.current[index - 1]?.focus();
      }
    } else if (e.key === 'ArrowLeft' && index > 0) {
      e.preventDefault();
      inputsRef.current[index - 1]?.focus();
    } else if (e.key === 'ArrowRight' && index < 5) {
      e.preventDefault();
      inputsRef.current[index + 1]?.focus();
    }
  };

  const handlePaste = (e) => {
    e.preventDefault();
    const pasted = (e.clipboardData?.getData('text') || '').replace(/\D/g, '').slice(0, 6);
    if (!pasted) return;
    const next = Array.from({ length: 6 }, (_, i) => pasted[i] || '');
    const focusIdx = Math.min(pasted.length, 5);
    inputsRef.current[focusIdx]?.focus();
    emit(next);
  };

  return (
    <div className={`otp-grid ${hasError ? 'otp-error' : ''}`} onPaste={handlePaste} data-testid="otp-input">
      {digits.map((digit, idx) => (
        <input
          key={idx}
          ref={(el) => { inputsRef.current[idx] = el; }}
          type="text"
          inputMode="numeric"
          autoComplete={idx === 0 ? 'one-time-code' : 'off'}
          maxLength={6}
          disabled={disabled}
          value={digit}
          aria-label={`Digit ${idx + 1}`}
          data-selectable="true"
          className={`otp-cell ${digit ? 'is-filled' : ''}`}
          onChange={(e) => handleChange(idx, e.target.value)}
          onKeyDown={(e) => handleKeyDown(idx, e)}
          onFocus={(e) => e.target.select()}
        />
      ))}
    </div>
  );
}
