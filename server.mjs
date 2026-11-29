import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PUBLIC_DIR = path.join(__dirname, 'public');
const PORT = Number(process.env.PORT || 3000);
const HOST = process.env.HOST || '127.0.0.1';

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.ico': 'image/x-icon',
};

const state = {
  user: {
    name: 'Айгерим Нурланова',
    initials: 'АН',
    bloodType: 'A (II) Rh+',
    age: 27,
    city: 'Алматы',
    goalSteps: 8000,
    goalWater: 2.2,
    goalSleep: 8.0,
  },
  vitals: {
    heartRate: 68,
    sleepHours: 7.6,
    waterLiters: 1.7,
    steps: 6420,
    bloodPressure: '118/76',
    weightKg: 61.4,
  },
  weeklyActivity: [
    { day: 'Пн', steps: 7100, heartRate: 70, sleep: 7.2 },
    { day: 'Вт', steps: 8450, heartRate: 67, sleep: 7.8 },
    { day: 'Ср', steps: 6200, heartRate: 72, sleep: 6.9 },
    { day: 'Чт', steps: 9120, heartRate: 66, sleep: 8.1 },
    { day: 'Пт', steps: 7800, heartRate: 69, sleep: 7.5 },
    { day: 'Сб', steps: 10340, heartRate: 65, sleep: 8.4 },
    { day: 'Вс', steps: 6420, heartRate: 68, sleep: 7.6 },
  ],
  checkIn: {
    mood: 'good',
    energy: 4,
    stress: 2,
    note: 'Спокойное утро, лёгкая прогулка перед работой.',
    updatedAt: new Date().toISOString(),
  },
  medications: [
    { id: 1, name: 'Витамин D3', dosage: '2000 МЕ', schedule: '09:00 · После завтрака', taken: true },
    { id: 2, name: 'Магний B6', dosage: '400 мг', schedule: '14:00 · Во время обеда', taken: false },
    { id: 3, name: 'Омега-3', dosage: '1000 мг', schedule: '20:00 · После ужина', taken: false },
  ],
  doctors: [
    {
      id: 1,
      name: 'Д-р Алия Садыкова',
      specialty: 'Терапевт',
      specialtyKey: 'therapist',
      experience: '11 лет опыта',
      rating: 4.9,
      reviews: 148,
      price: '8 000 ₸',
      format: 'Онлайн · Видео',
      nextSlot: 'Сегодня, 16:30',
      initials: 'АС',
      accent: '#0F766E',
      bio: 'Профилактика, интерпретация анализов, комплексное ведение пациентов.',
    },
    {
      id: 2,
      name: 'Д-р Данияр Касымов',
      specialty: 'Кардиолог',
      specialtyKey: 'cardio',
      experience: '14 лет опыта',
      rating: 4.95,
      reviews: 204,
      price: '12 000 ₸',
      format: 'Онлайн / Клиника',
      nextSlot: 'Завтра, 10:00',
      initials: 'ДК',
      accent: '#0369A1',
      bio: 'Контроль артериального давления, ЭКГ, спортивная кардиология.',
    },
    {
      id: 3,
      name: 'Д-р Мадина Ермекова',
      specialty: 'Эндокринолог',
      specialtyKey: 'endo',
      experience: '9 лет опыта',
      rating: 4.85,
      reviews: 96,
      price: '10 500 ₸',
      format: 'Онлайн · Видео',
      nextSlot: 'Завтра, 14:30',
      initials: 'МЕ',
      accent: '#7C3AED',
      bio: 'Щитовидная железа, обмен веществ, коррекция дефицитов витаминов.',
    },
    {
      id: 4,
      name: 'Д-р Тимур Алимов',
      specialty: 'Нутрициолог',
      specialtyKey: 'nutrition',
      experience: '7 лет опыта',
      rating: 4.8,
      reviews: 82,
      price: '9 000 ₸',
      format: 'Онлайн · Чат / Видео',
      nextSlot: 'Послезавтра, 11:00',
      initials: 'ТА',
      accent: '#B45309',
      bio: 'Сбалансированный рацион, энергия в течение дня, мягкая коррекция веса.',
    },
  ],
  appointments: [
    {
      id: 101,
      doctorId: 1,
      doctorName: 'Д-р Алия Садыкова',
      specialty: 'Терапевт',
      date: '2026-12-01',
      time: '16:30',
      format: 'Онлайн · Видео',
      notes: 'Разбор результатов общего анализа крови и витамина D',
      status: 'confirmed',
    },
  ],
  metricsLog: [
    { id: 1, type: 'Пульс', value: '68 уд/мин', status: 'normal', time: 'Сегодня, 08:30', note: 'В покое' },
    { id: 2, type: 'Давление', value: '118/76 мм рт. ст.', status: 'normal', time: 'Сегодня, 08:35', note: 'После пробуждения' },
    { id: 3, type: 'Сон', value: '7.6 ч', status: 'normal', time: 'Сегодня, 07:15', note: 'Глубокий сон 2.1 ч' },
    { id: 4, type: 'Вода', value: '1.7 л', status: 'attention', time: 'Сегодня, 15:10', note: 'Осталось 0.5 л до цели' },
  ],
};

let nextId = 500;

function computeSanaScore() {
  const sleepRatio = Math.min(1, state.vitals.sleepHours / state.user.goalSleep);
  const waterRatio = Math.min(1, state.vitals.waterLiters / state.user.goalWater);
  const stepsRatio = Math.min(1, state.vitals.steps / state.user.goalSteps);
  const takenCount = state.medications.filter((m) => m.taken).length;
  const medRatio = state.medications.length ? takenCount / state.medications.length : 1;
  const moodBonus = state.checkIn.mood === 'great' ? 1 : state.checkIn.mood === 'good' ? 0.9 : state.checkIn.mood === 'ok' ? 0.72 : 0.55;

  const score = Math.round(
    (sleepRatio * 25 + waterRatio * 20 + stepsRatio * 25 + medRatio * 15 + moodBonus * 15)
  );
  return Math.max(40, Math.min(100, score));
}

function sendJson(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Cache-Control': 'no-store',
  });
  res.end(body);
}

async function readBody(req) {
  const chunks = [];
  for await (const chunk of req) {
    chunks.push(chunk);
  }
  const raw = Buffer.concat(chunks).toString('utf8');
  if (!raw) return {};
  return JSON.parse(raw);
}

function generateAssistantReply(message) {
  const text = String(message || '').toLowerCase();
  if (text.includes('голов') || text.includes('мигрен')) {
    return {
      title: 'Рекомендации при головной боли',
      reply:
        'Проверьте уровень гидратации (выпейте стакан воды), отдохните от экрана 15–20 минут в проветриваемом помещении и измерьте артериальное давление. Если боль острая, внезапная или сопровождается температурой/нарушением зрения — обратитесь за неотложной помощью.',
      suggestedSpecialty: 'Терапевт',
    };
  }
  if (text.includes('сон') || text.includes('бессон') || text.includes('устал')) {
    return {
      title: 'Гигиена сна и восстановление',
      reply:
        `Ваш последний показатель сна — ${state.vitals.sleepHours} ч (цель ${state.user.goalSleep} ч). Попробуйте убрать яркие экраны за 45 минут до сна, снизить кофеин после 14:00 и зафиксировать время подъёма. Магний вечером также часто помогает расслаблению (согласуйте с врачом).`,
      suggestedSpecialty: 'Эндокринолог',
    };
  }
  if (text.includes('давлен') || text.includes('пульс') || text.includes('сердц')) {
    return {
      title: 'Контроль пульса и давления',
      reply:
        `Текущие сохранённые показатели: пульс ${state.vitals.heartRate} уд/мин, давление ${state.vitals.bloodPressure} мм рт. ст. Измеряйте давление сидя после 5 минут покоя. При показателях выше 140/90 или перебоях в ритме рекомендуем консультацию кардиолога.`,
      suggestedSpecialty: 'Кардиолог',
    };
  }
  if (text.includes('вод') || text.includes('питан') || text.includes('витамин')) {
    return {
      title: 'Водный баланс и рацион',
      reply:
        `Сегодня выпито ${state.vitals.waterLiters} л из цели ${state.user.goalWater} л. Распределите оставшийся объём небольшими порциями. Для подбора дозировок витаминов (D3, железо, B12) лучше ориентироваться на свежие лабораторные анализы.`,
      suggestedSpecialty: 'Нутрициолог',
    };
  }
  return {
    title: 'Персональная сводка Sana',
    reply:
      `Ваш текущий индекс Sana Score — ${computeSanaScore()}/100. Пульс ${state.vitals.heartRate} уд/мин, шаги ${state.vitals.steps.toLocaleString('ru-RU')}, сон ${state.vitals.sleepHours} ч. Опишите подробнее симптомы (например: «болит голова», «проблемы со сном», «высокий пульс»), и я подскажу дальнейшие шаги.`,
    suggestedSpecialty: 'Терапевт',
  };
}

async function handleApi(req, res, url) {
  try {
    if (req.method === 'GET' && url.pathname === '/api/state') {
      return sendJson(res, 200, {
        ...state,
        sanaScore: computeSanaScore(),
      });
    }

    if (req.method === 'POST' && url.pathname === '/api/water') {
      const body = await readBody(req);
      const delta = Number(body.delta ?? 0.25);
      state.vitals.waterLiters = Math.max(0, Number((state.vitals.waterLiters + delta).toFixed(2)));
      state.metricsLog.unshift({
        id: ++nextId,
        type: 'Вода',
        value: `${state.vitals.waterLiters} л`,
        status: state.vitals.waterLiters >= state.user.goalWater ? 'normal' : 'attention',
        time: 'Только что',
        note: delta > 0 ? `+${Math.round(delta * 1000)} мл добавлено` : 'Скорректировано',
      });
      return sendJson(res, 200, { vitals: state.vitals, metricsLog: state.metricsLog, sanaScore: computeSanaScore() });
    }

    if (req.method === 'POST' && url.pathname === '/api/metrics') {
      const body = await readBody(req);
      const { type, value, note } = body;
      if (!type || !value) {
        return sendJson(res, 400, { error: 'Укажите тип и значение показателя.' });
      }
      const numeric = parseFloat(String(value).replace(',', '.'));
      let status = 'normal';
      let formatted = String(value).trim();

      if (type === 'Пульс' && !Number.isNaN(numeric)) {
        state.vitals.heartRate = Math.round(numeric);
        state.weeklyActivity[state.weeklyActivity.length - 1].heartRate = Math.round(numeric);
        formatted = `${Math.round(numeric)} уд/мин`;
        if (numeric < 50 || numeric > 100) status = 'attention';
      } else if (type === 'Сон' && !Number.isNaN(numeric)) {
        state.vitals.sleepHours = Number(numeric.toFixed(1));
        state.weeklyActivity[state.weeklyActivity.length - 1].sleep = Number(numeric.toFixed(1));
        formatted = `${numeric.toFixed(1)} ч`;
        if (numeric < 6.5) status = 'attention';
      } else if (type === 'Вода' && !Number.isNaN(numeric)) {
        state.vitals.waterLiters = Number(numeric.toFixed(2));
        formatted = `${numeric.toFixed(2)} л`;
        if (numeric < state.user.goalWater) status = 'attention';
      } else if (type === 'Шаги' && !Number.isNaN(numeric)) {
        state.vitals.steps = Math.round(numeric);
        state.weeklyActivity[state.weeklyActivity.length - 1].steps = Math.round(numeric);
        formatted = `${Math.round(numeric).toLocaleString('ru-RU')} шагов`;
      } else if (type === 'Давление') {
        state.vitals.bloodPressure = formatted.replace(/\s*мм.*$/i, '');
        formatted = `${state.vitals.bloodPressure} мм рт. ст.`;
      } else if (type === 'Вес' && !Number.isNaN(numeric)) {
        state.vitals.weightKg = Number(numeric.toFixed(1));
        formatted = `${numeric.toFixed(1)} кг`;
      }

      const entry = {
        id: ++nextId,
        type,
        value: formatted,
        status,
        time: 'Только что',
        note: (note || '').trim() || 'Добавлено вручную',
      };
      state.metricsLog.unshift(entry);
      return sendJson(res, 201, {
        entry,
        vitals: state.vitals,
        weeklyActivity: state.weeklyActivity,
        metricsLog: state.metricsLog,
        sanaScore: computeSanaScore(),
      });
    }

    if (req.method === 'POST' && url.pathname === '/api/checkin') {
      const body = await readBody(req);
      state.checkIn = {
        mood: body.mood || state.checkIn.mood,
        energy: Number(body.energy || state.checkIn.energy),
        stress: Number(body.stress || state.checkIn.stress),
        note: String(body.note ?? state.checkIn.note).trim(),
        updatedAt: new Date().toISOString(),
      };
      return sendJson(res, 200, { checkIn: state.checkIn, sanaScore: computeSanaScore() });
    }

    if (req.method === 'POST' && url.pathname.startsWith('/api/medications/') && url.pathname.endsWith('/toggle')) {
      const id = Number(url.pathname.split('/')[3]);
      const med = state.medications.find((m) => m.id === id);
      if (!med) return sendJson(res, 404, { error: 'Препарат не найден' });
      med.taken = !med.taken;
      return sendJson(res, 200, { medications: state.medications, sanaScore: computeSanaScore() });
    }

    if (req.method === 'POST' && url.pathname === '/api/medications') {
      const body = await readBody(req);
      if (!body.name) return sendJson(res, 400, { error: 'Введите название препарата' });
      const med = {
        id: ++nextId,
        name: String(body.name).trim(),
        dosage: String(body.dosage || '1 доза').trim(),
        schedule: String(body.schedule || 'Ежедневно').trim(),
        taken: false,
      };
      state.medications.push(med);
      return sendJson(res, 201, { medications: state.medications, sanaScore: computeSanaScore() });
    }

    if (req.method === 'POST' && url.pathname === '/api/appointments') {
      const body = await readBody(req);
      const doctor = state.doctors.find((d) => d.id === Number(body.doctorId));
      if (!doctor) return sendJson(res, 400, { error: 'Выберите врача' });
      const appointment = {
        id: ++nextId,
        doctorId: doctor.id,
        doctorName: doctor.name,
        specialty: doctor.specialty,
        date: String(body.date || '2026-12-02'),
        time: String(body.time || '11:00'),
        format: String(body.format || doctor.format),
        notes: String(body.notes || '').trim() || 'Плановая консультация',
        status: 'confirmed',
      };
      state.appointments.unshift(appointment);
      return sendJson(res, 201, { appointment, appointments: state.appointments });
    }

    if (req.method === 'DELETE' && url.pathname.startsWith('/api/appointments/')) {
      const id = Number(url.pathname.split('/')[3]);
      state.appointments = state.appointments.filter((a) => a.id !== id);
      return sendJson(res, 200, { appointments: state.appointments });
    }

    if (req.method === 'POST' && url.pathname === '/api/assistant') {
      const body = await readBody(req);
      const result = generateAssistantReply(body.message);
      return sendJson(res, 200, result);
    }

    return sendJson(res, 404, { error: 'API endpoint not found' });
  } catch (err) {
    return sendJson(res, 500, { error: 'Server error', details: err.message });
  }
}

async function serveStatic(res, url) {
  const safePath = url.pathname === '/' ? '/index.html' : url.pathname;
  const filePath = path.normalize(path.join(PUBLIC_DIR, safePath));
  if (!filePath.startsWith(PUBLIC_DIR)) {
    res.writeHead(403);
    res.end('Forbidden');
    return;
  }
  try {
    const data = await fs.readFile(filePath);
    const ext = path.extname(filePath).toLowerCase();
    res.writeHead(200, {
      'Content-Type': MIME_TYPES[ext] || 'application/octet-stream',
      'Cache-Control': 'no-cache',
    });
    res.end(data);
  } catch {
    try {
      const indexHtml = await fs.readFile(path.join(PUBLIC_DIR, 'index.html'));
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      res.end(indexHtml);
    } catch {
      res.writeHead(404);
      res.end('Not Found');
    }
  }
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
  if (url.pathname.startsWith('/api/')) {
    await handleApi(req, res, url);
    return;
  }
  await serveStatic(res, url);
});

server.listen(PORT, HOST, () => {
  console.log(`Sana Health server running at http://${HOST}:${PORT}`);
});
