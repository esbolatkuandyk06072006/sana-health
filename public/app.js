const VIEW_META = {
  dashboard: {
    title: 'Обзор здоровья',
    subtitle: 'Персональная сводка показателей и плана на сегодня',
  },
  doctors: {
    title: 'Врачи и телемедицина',
    subtitle: 'Выберите специалиста для онлайн-видеоконсультации или визита',
  },
  metrics: {
    title: 'Дневник показателей',
    subtitle: 'Фиксируйте давление, пульс, сон и активность в одном месте',
  },
  medications: {
    title: 'Лекарства и витамины',
    subtitle: 'Удобный контроль ежедневного расписания приёма',
  },
  assistant: {
    title: 'ИИ-помощник Sana',
    subtitle: 'Подсказки по самочувствию и выбору профильного врача',
  },
};

let appState = null;
let currentView = 'dashboard';
let currentChartMetric = 'steps';
let currentSpecFilter = 'all';
let selectedMood = 'good';

const $ = (sel) => document.querySelector(sel);
const $$ = (sel) => Array.from(document.querySelectorAll(sel));

function showToast(message) {
  const toast = $('#toast');
  toast.textContent = message;
  toast.classList.add('show');
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => toast.classList.remove('show'), 2600);
}

async function api(path, options = {}) {
  const res = await fetch(path, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Ошибка запроса');
  return data;
}

function switchView(view) {
  currentView = view;
  $$('.view').forEach((el) => el.classList.toggle('active', el.id === `view-${view}`));
  $$('.nav-item, .mobile-nav-item').forEach((btn) =>
    btn.classList.toggle('active', btn.dataset.view === view)
  );
  const meta = VIEW_META[view] || VIEW_META.dashboard;
  $('#page-title').textContent = meta.title;
  $('#page-subtitle').textContent = meta.subtitle;
}

function escapeHtml(str) {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function renderScore() {
  const score = appState.sanaScore;
  $('#sana-score-value').textContent = score;
  const circumference = 2 * Math.PI * 56;
  const offset = circumference * (1 - score / 100);
  $('#score-ring-progress').style.strokeDashoffset = offset.toFixed(1);

  const badge = $('#sana-score-status');
  if (score >= 85) {
    badge.textContent = 'Отличный баланс';
    badge.className = 'pill pill-emerald';
  } else if (score >= 70) {
    badge.textContent = 'Хороший ритм';
    badge.className = 'pill pill-emerald';
  } else {
    badge.textContent = 'Требует внимания';
    badge.className = 'pill pill-amber';
  }

  const waterLeft = Math.max(0, appState.user.goalWater - appState.vitals.waterLiters).toFixed(1);
  const pendingMeds = appState.medications.filter((m) => !m.taken).length;
  $('#sana-score-hint').textContent =
    waterLeft > 0 || pendingMeds > 0
      ? `До цели дня: ещё ${waterLeft} л воды и ${pendingMeds} невыполненных пункта по препаратам.`
      : 'Все цели по воде и приёму препаратов на сегодня выполнены. Отличная работа!';

  $('#hero-bp').textContent = appState.vitals.bloodPressure;
  $('#hero-weight').textContent = `${appState.vitals.weightKg} кг`;
}

function renderVitals() {
  const { vitals, user } = appState;
  $('#stat-hr').textContent = vitals.heartRate;
  $('#stat-sleep').textContent = vitals.sleepHours;
  $('#stat-water').textContent = vitals.waterLiters;
  $('#stat-steps').textContent = vitals.steps.toLocaleString('ru-RU');

  const sleepPct = Math.min(100, Math.round((vitals.sleepHours / user.goalSleep) * 100));
  const waterPct = Math.min(100, Math.round((vitals.waterLiters / user.goalWater) * 100));
  const stepsPct = Math.min(100, Math.round((vitals.steps / user.goalSteps) * 100));

  $('#bar-sleep').style.width = `${sleepPct}%`;
  $('#bar-water').style.width = `${waterPct}%`;
  $('#bar-steps').style.width = `${stepsPct}%`;

  const waterLeft = Math.max(0, user.goalWater - vitals.waterLiters).toFixed(2);
  $('#water-foot').textContent = Number(waterLeft) === 0 ? 'Цель выполнена!' : `Осталось ${waterLeft} л`;
  $('#steps-foot').textContent = `${stepsPct}% дневной цели`;
}

function renderNextAppointment() {
  const container = $('#dashboard-next-appt');
  const next = appState.appointments[0];
  $('#nav-appointments-count').textContent = appState.appointments.length;

  if (!next) {
    container.innerHTML = `
      <div>
        <div class="pill pill-amber">Нет активных записей</div>
        <h3 style="margin-top:10px">Запланируйте консультацию</h3>
        <p class="muted" style="margin-top:4px">Онлайн-приём с врачом занимает от 15 минут.</p>
      </div>
      <button class="btn btn-primary full-width" data-goto="doctors" type="button">Выбрать врача</button>
    `;
    return;
  }

  container.innerHTML = `
    <div>
      <div class="pill pill-emerald">Ближайшая консультация</div>
      <h3 style="margin-top:10px">Онлайн-приём подтверждён</h3>
    </div>
    <div class="appt-highlight">
      <div class="appt-doc-name">${escapeHtml(next.doctorName)}</div>
      <div class="appt-meta">${escapeHtml(next.specialty)} · ${escapeHtml(next.format)}</div>
      <div class="appt-meta"><strong>${escapeHtml(next.date)} в ${escapeHtml(next.time)}</strong></div>
      <div class="appt-meta">${escapeHtml(next.notes)}</div>
    </div>
    <button class="btn btn-soft full-width" data-goto="doctors" type="button">Управлять записями</button>
  `;
}

function renderChart() {
  const data = appState.weeklyActivity;
  const maxMap = {
    steps: Math.max(...data.map((d) => d.steps), 10000),
    heartRate: 100,
    sleep: 10,
  };
  const maxVal = maxMap[currentChartMetric];

  const html = `
    <div class="bar-chart">
      ${data
        .map((item, idx) => {
          const val = item[currentChartMetric];
          const pct = Math.max(12, Math.min(100, Math.round((val / maxVal) * 100)));
          const label =
            currentChartMetric === 'steps'
              ? `${(val / 1000).toFixed(1)}k`
              : currentChartMetric === 'sleep'
              ? `${val}ч`
              : `${val}`;
          const isToday = idx === data.length - 1;
          return `
            <div class="bar-col ${isToday ? 'today' : ''}">
              <span class="bar-val">${label}</span>
              <div class="bar-track">
                <div class="bar-stick" style="height:${pct}%"></div>
              </div>
              <span class="bar-day">${item.day}</span>
            </div>
          `;
        })
        .join('')}
    </div>
  `;
  $('#weekly-chart').innerHTML = html;
}

function renderMedications() {
  const taken = appState.medications.filter((m) => m.taken).length;
  $('#meds-summary-text').textContent = `${taken} из ${appState.medications.length} выполнено`;

  const markup = appState.medications
    .map(
      (med) => `
      <div class="med-item ${med.taken ? 'taken' : ''}" data-toggle-med="${med.id}">
        <div class="med-check">${med.taken ? '✓' : ''}</div>
        <div>
          <div class="med-name">${escapeHtml(med.name)} · ${escapeHtml(med.dosage)}</div>
          <div class="med-meta">${escapeHtml(med.schedule)}</div>
        </div>
      </div>
    `
    )
    .join('');

  $('#dashboard-med-list').innerHTML = markup;
  $('#full-med-list').innerHTML = markup;
}

function renderDoctors() {
  const query = ($('#doctor-search').value || '').trim().toLowerCase();
  const filtered = appState.doctors.filter((doc) => {
    const matchSpec = currentSpecFilter === 'all' || doc.specialtyKey === currentSpecFilter;
    const matchQuery =
      !query ||
      doc.name.toLowerCase().includes(query) ||
      doc.specialty.toLowerCase().includes(query) ||
      doc.bio.toLowerCase().includes(query);
    return matchSpec && matchQuery;
  });

  if (!filtered.length) {
    $('#doctors-grid').innerHTML = `<div class="card"><p class="muted">По вашему запросу врачи не найдены.</p></div>`;
    return;
  }

  $('#doctors-grid').innerHTML = filtered
    .map(
      (doc) => `
      <article class="card doctor-card">
        <div class="doctor-top">
          <div class="doc-avatar" style="background:${doc.accent}">${escapeHtml(doc.initials)}</div>
          <div>
            <div class="doc-name">${escapeHtml(doc.name)}</div>
            <div class="doc-spec">${escapeHtml(doc.specialty)} · ${escapeHtml(doc.experience)}</div>
          </div>
          <div class="doc-rating">★ ${doc.rating}</div>
        </div>
        <p class="doc-bio">${escapeHtml(doc.bio)}</p>
        <div class="doc-footer">
          <div>
            <div class="doc-price">${escapeHtml(doc.price)}</div>
            <div class="doc-slot">Ближайший слот: ${escapeHtml(doc.nextSlot)}</div>
          </div>
          <button class="btn btn-primary" data-book-doctor="${doc.id}" type="button">Записаться</button>
        </div>
      </article>
    `
    )
    .join('');
}

function renderAppointments() {
  const list = $('#appointments-list');
  if (!appState.appointments.length) {
    list.innerHTML = `<p class="muted">Пока нет запланированных консультаций. Выберите врача выше.</p>`;
    return;
  }

  list.innerHTML = appState.appointments
    .map(
      (appt) => `
      <div class="appointment-row">
        <div>
          <div class="appt-doc-name">${escapeHtml(appt.doctorName)} <span class="muted">(${escapeHtml(appt.specialty)})</span></div>
          <div class="appt-meta">${escapeHtml(appt.date)} · ${escapeHtml(appt.time)} · ${escapeHtml(appt.format)}</div>
          <div class="appt-meta">${escapeHtml(appt.notes)}</div>
        </div>
        <button class="btn btn-danger-soft" data-cancel-appt="${appt.id}" type="button">Отменить</button>
      </div>
    `
    )
    .join('');
}

function renderMetricsLog() {
  $('#metrics-log-list').innerHTML = appState.metricsLog
    .map(
      (item) => `
      <div class="metric-row">
        <div>
          <div class="metric-title">${escapeHtml(item.type)}</div>
          <div class="metric-note">${escapeHtml(item.note)} · ${escapeHtml(item.time)}</div>
        </div>
        <div class="metric-right">
          <div class="metric-val">${escapeHtml(item.value)}</div>
          <span class="pill ${item.status === 'normal' ? 'pill-emerald' : 'pill-amber'}">
            ${item.status === 'normal' ? 'В норме' : 'Внимание'}
          </span>
        </div>
      </div>
    `
    )
    .join('');
}

function renderCheckIn() {
  selectedMood = appState.checkIn.mood;
  $$('#mood-selector .mood-btn').forEach((btn) =>
    btn.classList.toggle('active', btn.dataset.mood === selectedMood)
  );
  $('#energy-range').value = appState.checkIn.energy;
  $('#stress-range').value = appState.checkIn.stress;
  $('#energy-val').textContent = `${appState.checkIn.energy}/5`;
  $('#stress-val').textContent = `${appState.checkIn.stress}/5`;
}

function renderAll() {
  $('#user-name').textContent = appState.user.name;
  $('#user-initials').textContent = appState.user.initials;
  $('#user-details').textContent = `${appState.user.bloodType} · ${appState.user.city}`;

  renderScore();
  renderVitals();
  renderNextAppointment();
  renderChart();
  renderCheckIn();
  renderMedications();
  renderDoctors();
  renderAppointments();
  renderMetricsLog();
}

function openBookingModal(doctorId) {
  const doc = appState.doctors.find((d) => d.id === Number(doctorId));
  if (!doc) return;
  $('#booking-doctor-id').value = doc.id;
  $('#booking-doctor-subtitle').textContent = `${doc.name} · ${doc.specialty} (${doc.price})`;
  $('#booking-modal').hidden = false;
}

function closeBookingModal() {
  $('#booking-modal').hidden = true;
}

function openMetricModal() {
  $('#metric-modal').hidden = false;
}

function closeMetricModal() {
  $('#metric-modal').hidden = true;
}

async function submitMetricForm(form, shouldCloseModal = false) {
  const fd = new FormData(form);
  const payload = {
    type: fd.get('type'),
    value: fd.get('value'),
    note: fd.get('note'),
  };
  const data = await api('/api/metrics', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
  appState.vitals = data.vitals;
  appState.weeklyActivity = data.weeklyActivity;
  appState.metricsLog = data.metricsLog;
  appState.sanaScore = data.sanaScore;
  form.reset();
  if (shouldCloseModal) closeMetricModal();
  renderAll();
  showToast(`Показатель «${payload.type}» сохранён`);
}

function appendChatMessage(role, html) {
  const feed = $('#chat-feed');
  const div = document.createElement('div');
  div.className = `chat-msg ${role}`;
  div.innerHTML = `<div class="chat-bubble">${html}</div>`;
  feed.appendChild(div);
  feed.scrollTop = feed.scrollHeight;
}

async function sendAssistantMessage(text) {
  const clean = text.trim();
  if (!clean) return;
  appendChatMessage('user', escapeHtml(clean));
  $('#chat-input').value = '';
  try {
    const res = await api('/api/assistant', {
      method: 'POST',
      body: JSON.stringify({ message: clean }),
    });
    appendChatMessage(
      'bot',
      `<strong>${escapeHtml(res.title)}</strong><p>${escapeHtml(res.reply)}</p><p style="margin-top:8px"><button class="link-btn" data-goto="doctors" type="button">Рекомендуемый профиль: ${escapeHtml(res.suggestedSpecialty)} →</button></p>`
    );
  } catch (err) {
    showToast(err.message);
  }
}

function bindEvents() {
  document.addEventListener('click', async (e) => {
    const navBtn = e.target.closest('[data-view]');
    if (navBtn) {
      switchView(navBtn.dataset.view);
      return;
    }

    const gotoBtn = e.target.closest('[data-goto]');
    if (gotoBtn) {
      switchView(gotoBtn.dataset.goto);
      return;
    }

    const chartBtn = e.target.closest('[data-chart]');
    if (chartBtn) {
      currentChartMetric = chartBtn.dataset.chart;
      $$('#chart-tabs .seg-btn').forEach((b) =>
        b.classList.toggle('active', b.dataset.chart === currentChartMetric)
      );
      renderChart();
      return;
    }

    const moodBtn = e.target.closest('[data-mood]');
    if (moodBtn) {
      selectedMood = moodBtn.dataset.mood;
      $$('#mood-selector .mood-btn').forEach((b) =>
        b.classList.toggle('active', b.dataset.mood === selectedMood)
      );
      return;
    }

    const medItem = e.target.closest('[data-toggle-med]');
    if (medItem) {
      const id = medItem.dataset.toggleMed;
      try {
        const res = await api(`/api/medications/${id}/toggle`, { method: 'POST' });
        appState.medications = res.medications;
        appState.sanaScore = res.sanaScore;
        renderScore();
        renderMedications();
      } catch (err) {
        showToast(err.message);
      }
      return;
    }

    const specChip = e.target.closest('[data-spec]');
    if (specChip) {
      currentSpecFilter = specChip.dataset.spec;
      $$('#specialty-filters .chip').forEach((c) =>
        c.classList.toggle('active', c.dataset.spec === currentSpecFilter)
      );
      renderDoctors();
      return;
    }

    const bookBtn = e.target.closest('[data-book-doctor]');
    if (bookBtn) {
      openBookingModal(bookBtn.dataset.bookDoctor);
      return;
    }

    const cancelApptBtn = e.target.closest('[data-cancel-appt]');
    if (cancelApptBtn) {
      const id = cancelApptBtn.dataset.cancelAppt;
      try {
        const res = await api(`/api/appointments/${id}`, { method: 'DELETE' });
        appState.appointments = res.appointments;
        renderNextAppointment();
        renderAppointments();
        showToast('Запись отменена');
      } catch (err) {
        showToast(err.message);
      }
      return;
    }

    const promptBtn = e.target.closest('[data-prompt]');
    if (promptBtn) {
      sendAssistantMessage(promptBtn.dataset.prompt);
    }
  });

  $('#quick-water-btn').addEventListener('click', async () => {
    try {
      const res = await api('/api/water', {
        method: 'POST',
        body: JSON.stringify({ delta: 0.25 }),
      });
      appState.vitals = res.vitals;
      appState.metricsLog = res.metricsLog;
      appState.sanaScore = res.sanaScore;
      renderAll();
      showToast('+250 мл воды добавлено');
    } catch (err) {
      showToast(err.message);
    }
  });

  $('#energy-range').addEventListener('input', (e) => {
    $('#energy-val').textContent = `${e.target.value}/5`;
  });
  $('#stress-range').addEventListener('input', (e) => {
    $('#stress-val').textContent = `${e.target.value}/5`;
  });

  $('#save-checkin-btn').addEventListener('click', async () => {
    try {
      const res = await api('/api/checkin', {
        method: 'POST',
        body: JSON.stringify({
          mood: selectedMood,
          energy: Number($('#energy-range').value),
          stress: Number($('#stress-range').value),
        }),
      });
      appState.checkIn = res.checkIn;
      appState.sanaScore = res.sanaScore;
      renderScore();
      showToast('Чек-ин самочувствия сохранён');
    } catch (err) {
      showToast(err.message);
    }
  });

  $('#doctor-search').addEventListener('input', renderDoctors);

  $('#open-metric-modal-btn').addEventListener('click', openMetricModal);
  $('#close-metric-modal').addEventListener('click', closeMetricModal);
  $('#cancel-metric-btn').addEventListener('click', closeMetricModal);

  $('#close-booking-modal').addEventListener('click', closeBookingModal);
  $('#cancel-booking-btn').addEventListener('click', closeBookingModal);

  $('#inline-metric-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await submitMetricForm(e.currentTarget, false);
    } catch (err) {
      showToast(err.message);
    }
  });

  $('#modal-metric-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await submitMetricForm(e.currentTarget, true);
    } catch (err) {
      showToast(err.message);
    }
  });

  $('#add-med-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    try {
      const res = await api('/api/medications', {
        method: 'POST',
        body: JSON.stringify({
          name: fd.get('name'),
          dosage: fd.get('dosage'),
          schedule: fd.get('schedule'),
        }),
      });
      appState.medications = res.medications;
      appState.sanaScore = res.sanaScore;
      e.currentTarget.reset();
      renderScore();
      renderMedications();
      showToast('Препарат добавлен в расписание');
    } catch (err) {
      showToast(err.message);
    }
  });

  $('#booking-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    try {
      const res = await api('/api/appointments', {
        method: 'POST',
        body: JSON.stringify({
          doctorId: Number(fd.get('doctorId')),
          date: fd.get('date'),
          time: fd.get('time'),
          format: fd.get('format'),
          notes: fd.get('notes'),
        }),
      });
      appState.appointments = res.appointments;
      e.currentTarget.reset();
      closeBookingModal();
      renderNextAppointment();
      renderAppointments();
      showToast('Запись к врачу подтверждена!');
    } catch (err) {
      showToast(err.message);
    }
  });

  $('#chat-form').addEventListener('submit', (e) => {
    e.preventDefault();
    sendAssistantMessage($('#chat-input').value);
  });
}

async function init() {
  bindEvents();
  try {
    appState = await api('/api/state');
    renderAll();
  } catch (err) {
    showToast('Не удалось загрузить данные сервера');
    console.error(err);
  }
}

init();
