'use strict';

(() => {
  const DEFAULT_EXAMPLES = [
    'Build a modern website quickly.',
    'Create a website with 5 pages, login, dashboard and contact form. The client will provide the content. Deliver by December 20.',
    'Develop a simple e-commerce website with product listing, cart and payment integration.',
    'Create a portfolio website with 3 pages using React. Include an about section and project gallery.'
  ];

  const state = {
    lang: localStorage.getItem('br_lang') || 'en',
    filter: 'All',
    activeView: 'review',
    showHighlights: true,
    originalText: '',
    items: [],
    brief: {},
    checklist: [],
    questions: [],
    mode: 'deterministic',
    provider: 'rule-engine',
    validationLog: [],
    exampleIdx: 0,
    hasManualEdits: false
  };

  function getDict() {
    return (window.BRIEFREADY_I18N && window.BRIEFREADY_I18N[state.lang]) || window.BRIEFREADY_I18N?.en || {};
  }

  function t(key, fallback = '') {
    return getDict()[key] || fallback;
  }

  function applyLanguage(lang, triggerReanalyze = false) {
    state.lang = lang === 'ta' ? 'ta' : 'en';
    localStorage.setItem('br_lang', state.lang);
    document.documentElement.lang = state.lang;

    const dict = getDict();
    const titleEl = document.querySelector('title[data-i18n-title]');
    if (titleEl && dict[titleEl.dataset.i18nTitle]) {
      document.title = dict[titleEl.dataset.i18nTitle];
    }

    document.querySelectorAll('[data-i18n]').forEach((node) => {
      const key = node.dataset.i18n;
      if (dict[key]) node.textContent = dict[key];
    });
    document.querySelectorAll('[data-i18n-placeholder]').forEach((node) => {
      const key = node.dataset.i18nPlaceholder;
      if (dict[key]) node.placeholder = dict[key];
    });
    document.querySelectorAll('.lang-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.lang === state.lang);
    });

    if (el.requestInput) {
      if (el.toggleHighlightsBtn) {
        el.toggleHighlightsBtn.textContent = state.showHighlights
          ? t('hideHighlights', 'Hide Highlights')
          : t('showHighlights', 'Show Highlights');
      }
      if (state.originalText) {
        if (triggerReanalyze && !state.hasManualEdits) {
          runAnalyze();
        } else {
          renderReviewList();
          renderChecklist();
          renderQuestions();
          updateEngineBadge();
        }
      }
    }
  }

  const el = {
    requestInput: document.getElementById('requestInput'),
    charCounter: document.getElementById('charCounter'),
    analyzeBtn: document.getElementById('analyzeBtn'),
    exampleBtn: document.getElementById('exampleBtn'),
    clearBtn: document.getElementById('clearBtn'),
    analyzeStatus: document.getElementById('analyzeStatus'),
    resultsWorkspace: document.getElementById('resultsWorkspace'),
    statConfirmed: document.getElementById('statConfirmed'),
    statUnclear: document.getElementById('statUnclear'),
    statMissing: document.getElementById('statMissing'),
    statReadiness: document.getElementById('statReadiness'),
    readinessPercentLabel: document.getElementById('readinessPercentLabel'),
    readinessFill: document.getElementById('readinessFill'),
    statEngine: document.getElementById('statEngine'),
    statEngineDetail: document.getElementById('statEngineDetail'),
    trustBanner: document.getElementById('trustBanner'),
    sectionReview: document.getElementById('sectionReview'),
    sectionBrief: document.getElementById('sectionBrief'),
    checklistQuestionsGrid: document.getElementById('checklistQuestionsGrid'),
    sectionChecklist: document.getElementById('sectionChecklist'),
    sectionQuestions: document.getElementById('sectionQuestions'),
    highlightedOriginal: document.getElementById('highlightedOriginal'),
    toggleHighlightsBtn: document.getElementById('toggleHighlightsBtn'),
    copyOriginalBtn: document.getElementById('copyOriginalBtn'),
    reviewList: document.getElementById('reviewList'),
    copyReviewBtn: document.getElementById('copyReviewBtn'),
    briefOverview: document.getElementById('briefOverview'),
    briefObjectives: document.getElementById('briefObjectives'),
    briefScope: document.getElementById('briefScope'),
    briefFeatures: document.getElementById('briefFeatures'),
    briefConstraints: document.getElementById('briefConstraints'),
    briefTimeline: document.getElementById('briefTimeline'),
    briefResponsibilities: document.getElementById('briefResponsibilities'),
    briefAcceptance: document.getElementById('briefAcceptance'),
    copyBriefBtn: document.getElementById('copyBriefBtn'),
    copyEntireBtn: document.getElementById('copyEntireBtn'),
    checklistList: document.getElementById('checklistList'),
    checklistProgress: document.getElementById('checklistProgress'),
    addChecklistForm: document.getElementById('addChecklistForm'),
    newChecklistInput: document.getElementById('newChecklistInput'),
    copyChecklistBtn: document.getElementById('copyChecklistBtn'),
    questionsList: document.getElementById('questionsList'),
    addQuestionForm: document.getElementById('addQuestionForm'),
    newQuestionInput: document.getElementById('newQuestionInput'),
    clientMessagePreview: document.getElementById('clientMessagePreview'),
    copyQuestionsBtn: document.getElementById('copyQuestionsBtn'),
    toggleChatBtn: document.getElementById('toggleChatBtn'),
    closeChatBtn: document.getElementById('closeChatBtn'),
    chatDrawer: document.getElementById('chatDrawer'),
    chatLangSelect: document.getElementById('chatLangSelect'),
    chatMessages: document.getElementById('chatMessages'),
    chatForm: document.getElementById('chatForm'),
    chatInput: document.getElementById('chatInput'),
    toast: document.getElementById('toast')
  };

  document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.lang-btn').forEach((btn) => {
      btn.addEventListener('click', () => applyLanguage(btn.dataset.lang, true));
    });
    applyLanguage(state.lang, false);
  });

  if (!el.requestInput) return;

  function showToast(msg) {
    el.toast.textContent = msg;
    el.toast.classList.remove('hidden');
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => el.toast.classList.add('hidden'), 2600);
  }

  function setWorkflowStep(activeStep) {
    document.querySelectorAll('.wf-step').forEach((stepEl) => {
      const num = Number(stepEl.dataset.step);
      stepEl.classList.toggle('done', num < activeStep);
      stepEl.classList.toggle('active', num === activeStep);
    });
  }

  function updateCharCounter() {
    el.charCounter.textContent = `${el.requestInput.value.length} / 5000`;
  }

  function localizedLabel(label) {
    if (label === 'Confirmed') return t('labelConfirmed', 'Confirmed');
    if (label === 'Unclear') return t('labelUnclear', 'Unclear');
    return t('labelMissing', 'Missing');
  }

  function animateCounter(elNode, targetValue, suffix = '') {
    const start = 0;
    const duration = 480;
    const startTime = performance.now();
    function tick(now) {
      const progress = Math.min(1, (now - startTime) / duration);
      const eased = 1 - Math.pow(1 - progress, 3);
      const val = Math.round(start + (targetValue - start) * eased);
      elNode.textContent = `${val}${suffix}`;
      if (progress < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }

  function updateStatsAndReadiness(animate = false) {
    const confirmed = state.items.filter((i) => i.label === 'Confirmed').length;
    const unclear = state.items.filter((i) => i.label === 'Unclear').length;
    const missing = state.items.filter((i) => i.label === 'Missing').length;

    const totalWeight = confirmed + unclear * 0.7 + missing;
    const score = totalWeight > 0 ? Math.round((confirmed / totalWeight) * 100) : 0;

    if (animate) {
      el.readinessFill.style.width = '0%';
      animateCounter(el.statConfirmed, confirmed);
      animateCounter(el.statUnclear, unclear);
      animateCounter(el.statMissing, missing);
      animateCounter(el.statReadiness, score, '%');
      animateCounter(el.readinessPercentLabel, score, '%');
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          el.readinessFill.style.width = `${score}%`;
        });
      });
    } else {
      el.statConfirmed.textContent = confirmed;
      el.statUnclear.textContent = unclear;
      el.statMissing.textContent = missing;
      el.statReadiness.textContent = `${score}%`;
      el.readinessPercentLabel.textContent = `${score}%`;
      el.readinessFill.style.width = `${score}%`;
    }
  }

  function updateEngineBadge() {
    el.statEngine.querySelector('strong').textContent = state.mode === 'llm'
      ? `${t('engineLlm', 'LLM + Trust Gate')} (${state.provider})`
      : t('engineRule', 'Rule Engine + Gate');
    el.statEngineDetail.textContent = state.validationLog[0] || '';
    el.trustBanner.textContent = state.validationLog.join(' · ');
  }

  function pulseQuoteInOriginal(quote) {
    if (!quote) return;
    const marks = el.highlightedOriginal.querySelectorAll('mark');
    for (const mark of marks) {
      if (mark.textContent.toLowerCase() === quote.toLowerCase()) {
        mark.scrollIntoView({ behavior: 'smooth', block: 'center' });
        mark.classList.remove('hl-pulse');
        void mark.offsetWidth;
        mark.classList.add('hl-pulse');
        break;
      }
    }
  }

  function renderHighlightedOriginal() {
    const text = state.originalText;
    el.highlightedOriginal.innerHTML = '';
    if (!text) return;

    if (!state.showHighlights) {
      el.highlightedOriginal.textContent = text;
      return;
    }

    const spans = [];
    const lowerText = text.toLowerCase();

    for (const item of state.items) {
      if (!item.quote || (item.label !== 'Confirmed' && item.label !== 'Unclear')) continue;
      const idx = lowerText.indexOf(item.quote.toLowerCase());
      if (idx !== -1) {
        spans.push({ start: idx, end: idx + item.quote.length, label: item.label });
      }
    }

    spans.sort((a, b) => a.start - b.start);
    const merged = [];
    for (const s of spans) {
      if (merged.length === 0 || s.start >= merged[merged.length - 1].end) {
        merged.push(s);
      }
    }

    let cursor = 0;
    for (const s of merged) {
      if (s.start > cursor) {
        el.highlightedOriginal.appendChild(document.createTextNode(text.slice(cursor, s.start)));
      }
      const mark = document.createElement('mark');
      mark.className = s.label === 'Confirmed' ? 'hl-confirmed' : 'hl-unclear';
      mark.textContent = text.slice(s.start, s.end);
      el.highlightedOriginal.appendChild(mark);
      cursor = s.end;
    }
    if (cursor < text.length) {
      el.highlightedOriginal.appendChild(document.createTextNode(text.slice(cursor)));
    }
  }

  function renderReviewList() {
    el.reviewList.innerHTML = '';
    const filtered = state.filter === 'All'
      ? state.items
      : state.items.filter((i) => i.label === state.filter);

    if (filtered.length === 0) {
      const li = document.createElement('li');
      li.className = 'review-item';
      li.textContent = state.lang === 'ta' ? 'இந்தப் பிரிவில் தேவைகள் எதுவும் இல்லை.' : 'No requirements in this filter category.';
      el.reviewList.appendChild(li);
      return;
    }

    filtered.forEach((item, idx) => {
      const li = document.createElement('li');
      li.className = 'review-item';
      li.style.animationDelay = `${Math.min(idx * 35, 240)}ms`;

      const top = document.createElement('div');
      top.className = 'review-item-top';

      const badges = document.createElement('div');
      badges.className = 'review-badges';

      const labelBadge = document.createElement('span');
      labelBadge.className = `badge badge-${item.label.toLowerCase()}`;
      labelBadge.textContent = localizedLabel(item.label);
      badges.appendChild(labelBadge);

      const catBadge = document.createElement('span');
      catBadge.className = 'badge badge-cat';
      catBadge.textContent = item.category;
      badges.appendChild(catBadge);

      if (item.downgradedFrom) {
        const dg = document.createElement('span');
        dg.className = 'badge badge-review';
        dg.textContent = state.lang === 'ta'
          ? `${item.downgradedFrom} இலிருந்து மாற்றப்பட்டது`
          : `Downgraded from ${item.downgradedFrom}`;
        badges.appendChild(dg);
      }

      const controls = document.createElement('div');
      controls.style.display = 'flex';
      controls.style.gap = '0.35rem';
      controls.style.alignItems = 'center';

      const statusSelect = document.createElement('select');
      statusSelect.className = 'review-status-select';
      statusSelect.setAttribute('aria-label', `Status for ${item.point}`);
      ['Confirmed', 'Unclear', 'Missing'].forEach((optVal) => {
        const opt = document.createElement('option');
        opt.value = optVal;
        opt.textContent = localizedLabel(optVal);
        opt.selected = item.label === optVal;
        statusSelect.appendChild(opt);
      });
      statusSelect.addEventListener('change', () => {
        state.hasManualEdits = true;
        item.label = statusSelect.value;
        labelBadge.className = `badge badge-${item.label.toLowerCase()}`;
        labelBadge.textContent = localizedLabel(item.label);
        updateStatsAndReadiness();
        renderHighlightedOriginal();
        setWorkflowStep(4);
      });

      const removeBtn = document.createElement('button');
      removeBtn.type = 'button';
      removeBtn.className = 'btn btn-ghost btn-sm';
      removeBtn.textContent = '✕';
      removeBtn.setAttribute('aria-label', 'Remove requirement');
      removeBtn.addEventListener('click', () => {
        state.hasManualEdits = true;
        state.items = state.items.filter((x) => x !== item);
        updateStatsAndReadiness();
        renderReviewList();
        renderHighlightedOriginal();
      });

      controls.appendChild(statusSelect);
      controls.appendChild(removeBtn);

      top.appendChild(badges);
      top.appendChild(controls);
      li.appendChild(top);

      const editGrid = document.createElement('div');
      editGrid.className = 'review-edit-grid';

      const pointInput = document.createElement('input');
      pointInput.type = 'text';
      pointInput.className = 'review-point-input';
      pointInput.value = item.point || '';
      pointInput.setAttribute('aria-label', 'Edit requirement statement');
      pointInput.addEventListener('input', () => {
        state.hasManualEdits = true;
        item.point = pointInput.value;
        setWorkflowStep(4);
      });
      editGrid.appendChild(pointInput);

      if (item.quote) {
        const quoteEl = document.createElement('p');
        quoteEl.className = 'review-quote';
        quoteEl.title = state.lang === 'ta' ? 'அசல் உரையில் காண கிளிக் செய்யவும்' : 'Click to highlight in original request';
        quoteEl.textContent = state.lang === 'ta'
          ? `நேரடி மேற்கோள்: "${item.quote}"`
          : `Verbatim quote: "${item.quote}"`;
        quoteEl.addEventListener('click', () => pulseQuoteInOriginal(item.quote));
        editGrid.appendChild(quoteEl);
      }

      const reasonInput = document.createElement('input');
      reasonInput.type = 'text';
      reasonInput.className = 'review-sub-input';
      reasonInput.value = item.reason || '';
      reasonInput.setAttribute('aria-label', 'Edit explanation');
      reasonInput.addEventListener('input', () => {
        state.hasManualEdits = true;
        item.reason = reasonInput.value;
        setWorkflowStep(4);
      });
      editGrid.appendChild(reasonInput);

      if (item.label !== 'Confirmed') {
        const clarInput = document.createElement('input');
        clarInput.type = 'text';
        clarInput.className = 'review-sub-input';
        clarInput.value = item.clarificationNeeded || '';
        clarInput.placeholder = state.lang === 'ta' ? 'தெளிவுபடுத்த வேண்டிய விவரம்...' : 'What needs clarification...';
        clarInput.setAttribute('aria-label', 'Edit clarification needed');
        clarInput.addEventListener('input', () => {
          state.hasManualEdits = true;
          item.clarificationNeeded = clarInput.value;
          setWorkflowStep(4);
        });
        editGrid.appendChild(clarInput);
      }

      li.appendChild(editGrid);
      el.reviewList.appendChild(li);
    });
  }

  function syncTbcClass(input) {
    const val = input.value.trim();
    const isTbc = /^to be confirmed/i.test(val) || val.startsWith('உறுதிப்படுத்தப்பட வேண்டும்');
    input.classList.toggle('is-tbc', isTbc);
  }

  function getBriefFieldMap() {
    return [
      [el.briefOverview, 'projectOverview', t('fieldOverview', 'Project Overview')],
      [el.briefObjectives, 'objectives', t('fieldObjectives', 'Objectives')],
      [el.briefScope, 'confirmedScope', t('fieldScope', 'Confirmed Scope')],
      [el.briefFeatures, 'features', t('fieldFeatures', 'Features')],
      [el.briefConstraints, 'constraints', t('fieldConstraints', 'Constraints & Technologies')],
      [el.briefTimeline, 'timeline', t('fieldTimeline', 'Timeline')],
      [el.briefResponsibilities, 'responsibilities', t('fieldResponsibilities', 'Responsibilities')],
      [el.briefAcceptance, 'acceptanceCriteria', t('fieldAcceptance', 'Acceptance Criteria')]
    ];
  }

  function renderBriefFields() {
    const fallbackTbc = t('tbcText', 'To be confirmed');
    for (const [input, key] of getBriefFieldMap()) {
      input.value = state.brief[key] || fallbackTbc;
      syncTbcClass(input);
    }
  }

  function renderChecklist() {
    el.checklistList.innerHTML = '';
    const doneCount = state.checklist.filter((c) => c.done).length;
    el.checklistProgress.textContent = `${doneCount} / ${state.checklist.length}`;

    if (state.checklist.length === 0) {
      const empty = document.createElement('li');
      empty.className = 'muted';
      empty.textContent = t('emptyChecklist', 'No confirmed deliverables yet — add one below or confirm details with the client.');
      el.checklistList.appendChild(empty);
      return;
    }

    state.checklist.forEach((item, idx) => {
      const li = document.createElement('li');
      li.className = `checklist-item${item.done ? ' done' : ''}`;
      li.style.animationDelay = `${Math.min(idx * 45, 300)}ms`;

      const cb = document.createElement('input');
      cb.type = 'checkbox';
      cb.checked = Boolean(item.done);
      cb.setAttribute('aria-label', `Mark ${item.text} complete`);
      cb.addEventListener('change', () => {
        state.hasManualEdits = true;
        state.checklist[idx].done = cb.checked;
        renderChecklist();
        setWorkflowStep(5);
      });

      const txt = document.createElement('input');
      txt.type = 'text';
      txt.value = item.text;
      txt.setAttribute('aria-label', 'Edit checklist item label');
      txt.addEventListener('input', () => {
        state.hasManualEdits = true;
        state.checklist[idx].text = txt.value;
        setWorkflowStep(4);
      });

      const del = document.createElement('button');
      del.type = 'button';
      del.className = 'btn btn-ghost btn-sm';
      del.textContent = '✕';
      del.setAttribute('aria-label', 'Remove checklist item');
      del.addEventListener('click', () => {
        state.hasManualEdits = true;
        state.checklist.splice(idx, 1);
        renderChecklist();
      });

      li.appendChild(cb);
      li.appendChild(txt);
      li.appendChild(del);
      el.checklistList.appendChild(li);
    });
  }

  function buildClientMessage() {
    const selected = state.questions.filter((q) => q.selected && q.question.trim());
    if (selected.length === 0) {
      return t('noQuestionsSelected', 'No client questions selected.');
    }
    const lines = selected.map((q, idx) => `${idx + 1}. [${q.priority} · ${q.impactArea || 'Scope'}] ${q.question.trim()}`);
    return `${t('msgGreeting')}\n\n${lines.join('\n')}\n\n${t('msgClosing')}`;
  }

  function renderQuestions() {
    el.questionsList.innerHTML = '';
    if (state.questions.length === 0) {
      const empty = document.createElement('li');
      empty.className = 'muted';
      empty.textContent = state.lang === 'ta' ? 'நிலுவையில் கேள்விகள் எதுவும் இல்லை.' : 'No open clarification questions.';
      el.questionsList.appendChild(empty);
    } else {
      state.questions.forEach((q, idx) => {
        const li = document.createElement('li');
        li.className = 'question-item';
        li.style.animationDelay = `${Math.min(idx * 45, 320)}ms`;

        const cb = document.createElement('input');
        cb.type = 'checkbox';
        cb.checked = q.selected;
        cb.setAttribute('aria-label', `Include question ${idx + 1}`);
        cb.addEventListener('change', () => {
          state.hasManualEdits = true;
          state.questions[idx].selected = cb.checked;
          el.clientMessagePreview.textContent = buildClientMessage();
        });

        const body = document.createElement('div');
        body.className = 'question-body';

        const meta = document.createElement('div');
        meta.className = 'question-meta';

        const prio = document.createElement('span');
        prio.className = `badge prio-${q.priority}`;
        prio.textContent = `${q.priority}`;
        meta.appendChild(prio);

        if (q.impactArea) {
          const impact = document.createElement('span');
          impact.className = 'badge badge-cat';
          impact.textContent = q.impactArea;
          meta.appendChild(impact);
        }

        const src = document.createElement('span');
        src.className = 'badge badge-cat';
        src.textContent = q.quote ? `"${q.quote}"` : (q.sourceLabel || 'Custom');
        meta.appendChild(src);

        const input = document.createElement('input');
        input.type = 'text';
        input.value = q.question;
        input.setAttribute('aria-label', `Edit question ${idx + 1}`);
        input.addEventListener('input', () => {
          state.hasManualEdits = true;
          state.questions[idx].question = input.value;
          el.clientMessagePreview.textContent = buildClientMessage();
          setWorkflowStep(4);
        });

        body.appendChild(meta);
        body.appendChild(input);
        li.appendChild(cb);
        li.appendChild(body);
        el.questionsList.appendChild(li);
      });
    }
    el.clientMessagePreview.textContent = buildClientMessage();
  }

  function triggerPop(node) {
    if (!node || node.classList.contains('hidden')) return;
    node.classList.remove('section-pop');
    void node.offsetWidth;
    node.classList.add('section-pop');
  }

  function applyActiveView(viewName) {
    state.activeView = viewName;
    document.querySelectorAll('.view-tab').forEach((tab) => {
      const active = tab.dataset.view === viewName;
      tab.classList.toggle('active', active);
      tab.setAttribute('aria-selected', String(active));
    });

    const showAll = viewName === 'all';
    el.sectionReview.classList.toggle('hidden', !showAll && viewName !== 'review');
    el.sectionBrief.classList.toggle('hidden', !showAll && viewName !== 'brief');
    el.sectionChecklist.classList.toggle('hidden', !showAll && viewName !== 'checklist');
    el.sectionQuestions.classList.toggle('hidden', !showAll && viewName !== 'questions');

    if (el.checklistQuestionsGrid) {
      el.checklistQuestionsGrid.classList.toggle('hidden', !showAll && viewName !== 'checklist' && viewName !== 'questions');
      el.checklistQuestionsGrid.classList.toggle('single-col', viewName === 'checklist' || viewName === 'questions');
    }

    triggerPop(el.sectionReview);
    triggerPop(el.sectionBrief);
    triggerPop(el.sectionChecklist);
    triggerPop(el.sectionQuestions);
  }

  function renderAllResults(data) {
    state.originalText = data.originalText;
    state.items = data.items || [];
    state.brief = data.brief || {};
    state.checklist = data.checklist || [];
    state.questions = data.questions || [];
    state.mode = data.mode || 'deterministic';
    state.provider = data.provider || 'rule-engine';
    state.validationLog = data.validationLog || [];
    state.hasManualEdits = false;

    el.resultsWorkspace.classList.remove('hidden');
    triggerPop(el.resultsWorkspace);
    updateStatsAndReadiness(true);
    updateEngineBadge();
    renderHighlightedOriginal();
    renderReviewList();
    renderBriefFields();
    renderChecklist();
    renderQuestions();
    applyActiveView(state.activeView);
    setWorkflowStep(3);
    el.resultsWorkspace.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  async function runAnalyze() {
    const text = el.requestInput.value.trim();
    el.analyzeStatus.classList.remove('error', 'warning');

    if (!text) {
      el.analyzeStatus.textContent = t('errEmpty', 'Please paste a project request before clicking Analyse.');
      el.analyzeStatus.classList.add('error');
      el.requestInput.focus();
      return;
    }

    if (text.length > 5000) {
      el.analyzeStatus.textContent = t('errTooLong', 'Project request exceeds the 5000-character limit.');
      el.analyzeStatus.classList.add('error');
      return;
    }

    el.analyzeBtn.disabled = true;
    el.analyzeStatus.innerHTML = `<span class="spinner" aria-hidden="true"></span><span>${t('loadingAnalyze', 'Analysing request & verifying verbatim quotes...')}</span>`;
    setWorkflowStep(2);

    try {
      const res = await fetch('/api/analyze', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text, language: state.lang })
      });

      const contentType = res.headers.get('content-type') || '';
      const data = contentType.includes('application/json') ? await res.json() : null;
      if (!res.ok || !data) {
        throw new Error(data?.error || `HTTP ${res.status}`);
      }

      if (data.fallbackReason) {
        el.analyzeStatus.textContent = `${t('fallbackPrefix', 'Fallback notice: ')}${data.fallbackReason}`;
        el.analyzeStatus.classList.add('warning');
      } else {
        el.analyzeStatus.textContent = '';
      }

      renderAllResults(data);
    } catch (err) {
      el.resultsWorkspace.classList.add('hidden');
      el.analyzeStatus.textContent = `${t('errAnalyzeFailed', 'Analysis failed: ')}${err.message || 'Server unreachable'}`;
      el.analyzeStatus.classList.add('error');
      setWorkflowStep(1);
    } finally {
      el.analyzeBtn.disabled = false;
    }
  }

  async function copyText(text, label) {
    try {
      await navigator.clipboard.writeText(text);
    } catch {
      const ta = document.createElement('textarea');
      ta.value = text;
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      document.body.removeChild(ta);
    }
    showToast(label ? `${label} — ${t('copied', 'Copied!')}` : t('copied', 'Copied to clipboard!'));
  }

  function formatBriefSection() {
    const lines = [`# ${t('briefTitle', 'Draft Project Brief')}`];
    for (const [input, , label] of getBriefFieldMap()) {
      lines.push(`${label}: ${input.value}`);
    }
    return lines.join('\n');
  }

  function formatChecklistSection() {
    const lines = [`## ${t('checklistTitle', 'Deliverables Checklist')}`];
    if (state.checklist.length === 0) {
      lines.push(`- [ ] ${t('tbcText', 'To be confirmed')}`);
    } else {
      state.checklist.forEach((c) => {
        lines.push(`- [${c.done ? 'x' : ' '}] ${c.text}`);
      });
    }
    return lines.join('\n');
  }

  function formatReviewSection() {
    const lines = [`## ${t('reviewTitle', 'Requirements Review')}`];
    state.items.forEach((i) => {
      const quotePart = i.quote ? ` | "${i.quote}"` : '';
      lines.push(`- [${localizedLabel(i.label)}] (${i.category}) ${i.point}${quotePart} — ${i.reason}`);
    });
    return lines.join('\n');
  }

  // Event listeners
  el.requestInput.addEventListener('input', updateCharCounter);
  el.analyzeBtn.addEventListener('click', runAnalyze);

  el.exampleBtn.addEventListener('click', () => {
    el.requestInput.value = DEFAULT_EXAMPLES[state.exampleIdx % DEFAULT_EXAMPLES.length];
    state.exampleIdx += 1;
    updateCharCounter();
    el.analyzeStatus.textContent = '';
    el.analyzeStatus.classList.remove('error', 'warning');
  });

  el.clearBtn.addEventListener('click', () => {
    el.requestInput.value = '';
    updateCharCounter();
    el.analyzeStatus.textContent = '';
    el.analyzeStatus.classList.remove('error', 'warning');
    el.resultsWorkspace.classList.add('hidden');
    state.originalText = '';
    state.items = [];
    state.brief = {};
    state.checklist = [];
    state.questions = [];
    state.hasManualEdits = false;
    setWorkflowStep(1);
  });

  document.querySelectorAll('.sample-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      el.requestInput.value = btn.dataset.sample;
      updateCharCounter();
      runAnalyze();
    });
  });

  document.querySelectorAll('.view-tab').forEach((tab) => {
    tab.addEventListener('click', () => applyActiveView(tab.dataset.view));
  });

  document.querySelectorAll('.filter-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.filter = btn.dataset.filter;
      document.querySelectorAll('.filter-btn').forEach((b) => b.classList.toggle('active', b === btn));
      renderReviewList();
    });
  });

  el.toggleHighlightsBtn.addEventListener('click', () => {
    state.showHighlights = !state.showHighlights;
    el.toggleHighlightsBtn.textContent = state.showHighlights
      ? t('hideHighlights', 'Hide Highlights')
      : t('showHighlights', 'Show Highlights');
    renderHighlightedOriginal();
  });

  getBriefFieldMap().forEach(([input, key]) => {
    input.addEventListener('input', () => {
      state.hasManualEdits = true;
      state.brief[key] = input.value;
      syncTbcClass(input);
      setWorkflowStep(4);
    });
  });

  el.addChecklistForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const val = el.newChecklistInput.value.trim();
    if (!val) return;
    state.hasManualEdits = true;
    state.checklist.push({ id: `chk-${Date.now()}`, text: val, quote: '', category: 'Deliverable', done: false });
    el.newChecklistInput.value = '';
    renderChecklist();
    setWorkflowStep(5);
  });

  el.addQuestionForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const val = el.newQuestionInput.value.trim();
    if (!val) return;
    state.hasManualEdits = true;
    state.questions.push({
      id: `q-${Date.now()}`,
      priority: 'Medium',
      impactArea: 'Scope',
      sourceLabel: 'Custom',
      quote: '',
      question: val,
      selected: true
    });
    el.newQuestionInput.value = '';
    renderQuestions();
    setWorkflowStep(6);
  });

  el.copyOriginalBtn.addEventListener('click', () => copyText(state.originalText, t('originalTitle')));
  el.copyReviewBtn.addEventListener('click', () => copyText(formatReviewSection(), t('reviewTitle')));
  el.copyBriefBtn.addEventListener('click', () => {
    copyText(formatBriefSection(), t('briefTitle'));
    setWorkflowStep(5);
  });
  el.copyChecklistBtn.addEventListener('click', () => {
    copyText(formatChecklistSection(), t('checklistTitle'));
    setWorkflowStep(5);
  });
  el.copyQuestionsBtn.addEventListener('click', () => {
    copyText(buildClientMessage(), t('questionsTitle'));
    setWorkflowStep(6);
  });
  el.copyEntireBtn.addEventListener('click', () => {
    const full = [
      '# BriefReady',
      '',
      `## ${t('originalTitle')}`,
      state.originalText,
      '',
      formatBriefSection(),
      '',
      formatChecklistSection(),
      '',
      `## ${t('questionsTitle')}`,
      buildClientMessage()
    ].join('\n');
    copyText(full, t('copyEntireBtn'));
    setWorkflowStep(6);
  });

  // Attractive Bottom-Left Assistant Chat Drawer
  function appendChatMessage(role, text) {
    const div = document.createElement('div');
    div.className = `chat-msg ${role === 'user' ? 'chat-user' : 'chat-bot'}`;
    div.textContent = text;
    el.chatMessages.appendChild(div);
    el.chatMessages.scrollTop = el.chatMessages.scrollHeight;
    return div;
  }

  function appendTypingIndicator() {
    const div = document.createElement('div');
    div.className = 'chat-msg chat-bot typing-indicator';
    div.innerHTML = '<span></span><span></span><span></span>';
    el.chatMessages.appendChild(div);
    el.chatMessages.scrollTop = el.chatMessages.scrollHeight;
    return div;
  }

  async function sendChatMessage(rawText) {
    const message = rawText.trim();
    if (!message) return;
    appendChatMessage('user', message);
    el.chatInput.value = '';
    const sendBtn = el.chatForm.querySelector('button[type="submit"]');
    if (sendBtn) sendBtn.disabled = true;
    const typingEl = appendTypingIndicator();

    try {
      const preferredLang = el.chatLangSelect.value || 'en';
      const res = await fetch('/api/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          message,
          targetLanguage: preferredLang,
          context: {
            originalText: state.originalText,
            items: state.items,
            brief: state.brief,
            questions: state.questions
          }
        })
      });
      const rawBody = await res.text();
      let data = null;
      try {
        data = rawBody ? JSON.parse(rawBody) : null;
      } catch {
        data = null;
      }
      typingEl.remove();
      if (!res.ok || !data) {
        throw new Error(data?.error || `Server returned HTTP ${res.status}`);
      }
      appendChatMessage('bot', data.reply);
    } catch (err) {
      typingEl.remove();
      appendChatMessage('bot', `Error: ${err.message}`);
    } finally {
      if (sendBtn) sendBtn.disabled = false;
      el.chatInput.focus();
    }
  }

  function toggleChat(forceOpen) {
    const shouldOpen = typeof forceOpen === 'boolean'
      ? forceOpen
      : el.chatDrawer.classList.contains('hidden');
    el.chatDrawer.classList.toggle('hidden', !shouldOpen);
    el.toggleChatBtn.setAttribute('aria-expanded', String(shouldOpen));
    if (shouldOpen) el.chatInput.focus();
  }

  el.toggleChatBtn.addEventListener('click', () => toggleChat());
  el.closeChatBtn.addEventListener('click', () => toggleChat(false));

  document.querySelectorAll('.chat-quick-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      const promptText = btn.dataset.promptKey ? t(btn.dataset.promptKey, btn.textContent) : btn.textContent;
      sendChatMessage(promptText);
    });
  });

  el.chatForm.addEventListener('submit', (e) => {
    e.preventDefault();
    sendChatMessage(el.chatInput.value);
  });

  const params = new URLSearchParams(window.location.search);
  if (params.get('sample') === '1') {
    el.requestInput.value = DEFAULT_EXAMPLES[0];
    updateCharCounter();
    runAnalyze();
  } else {
    updateCharCounter();
  }
})();
