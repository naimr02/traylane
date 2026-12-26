'use strict';

(function () {
  const THEME_KEY = 'traylane-theme';
  const THEMES = ['auto', 'light', 'dark'];
  const PRIORITIES = { URGENT: 'Urgent', HIGH: 'High', MEDIUM: 'Medium', LOW: 'Low' };
  const ACCENT_COUNT = 10;
  const POLL_MILLIS = 10000;
  const UNREACHABLE = "Can't reach your phone. Check that Web access is still on.";

  const darkQuery = window.matchMedia('(prefers-color-scheme: dark)');
  let theme = readTheme();

  // Runs while the head is still loading, so the page never flashes the wrong theme.
  applyTheme();
  darkQuery.addEventListener('change', applyTheme);

  document.addEventListener('DOMContentLoaded', function () {
    applyTheme();
    byId('theme').addEventListener('click', function () {
      theme = THEMES[(THEMES.indexOf(theme) + 1) % THEMES.length];
      try {
        localStorage.setItem(THEME_KEY, theme);
      } catch (error) {
        // Private browsing can refuse storage; the choice then lasts for this page.
      }
      applyTheme();
    });
    if (byId('login-form')) startLogin();
    if (byId('board')) startBoard();
  });

  function readTheme() {
    try {
      const stored = localStorage.getItem(THEME_KEY);
      return THEMES.includes(stored) ? stored : 'auto';
    } catch (error) {
      return 'auto';
    }
  }

  function applyTheme() {
    const dark = theme === 'dark' || (theme === 'auto' && darkQuery.matches);
    document.documentElement.dataset.theme = dark ? 'dark' : 'light';
    const button = byId('theme');
    if (button) button.textContent = 'Theme: ' + theme;
  }

  function byId(id) {
    return document.getElementById(id);
  }

  // Board text is only ever assigned through textContent, never parsed as HTML.
  function element(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
  }

  function startLogin() {
    const input = byId('password');
    const submit = byId('submit');
    const reveal = byId('reveal');
    const message = byId('message');

    reveal.addEventListener('click', function () {
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      reveal.textContent = show ? 'Hide' : 'Show';
      reveal.setAttribute('aria-pressed', String(show));
    });

    function countdown(seconds) {
      if (seconds <= 0) {
        message.textContent = '';
        submit.disabled = false;
        return;
      }
      submit.disabled = true;
      message.textContent = 'Too many attempts. Try again in ' + seconds + ' s.';
      setTimeout(function () { countdown(seconds - 1); }, 1000);
    }

    byId('login-form').addEventListener('submit', async function (event) {
      event.preventDefault();
      if (submit.disabled) return;
      submit.disabled = true;
      message.textContent = '';
      try {
        const response = await fetch('/api/login', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ password: input.value })
        });
        if (response.ok) {
          location.replace('/');
          return;
        }
        if (response.status === 429) {
          countdown(Number(response.headers.get('Retry-After')) || 30);
          return;
        }
        message.textContent = response.status === 401 ? 'Wrong password.' : "Couldn't sign in.";
        input.select();
      } catch (error) {
        message.textContent = UNREACHABLE;
      }
      submit.disabled = false;
    });
  }

  function startBoard() {
    const board = byId('board');
    const picker = byId('picker');
    const status = byId('status');
    const logout = byId('logout');
    const seenTasks = new Set();
    const openSubtasks = new Set();
    let selected = null;
    let lastBody = null;
    let timer = null;
    let busy = false;

    async function refresh() {
      if (busy) return;
      busy = true;
      clearTimeout(timer);
      try {
        const response = await fetch('/api/board', { cache: 'no-store' });
        if (response.status === 401) {
          location.replace('/login');
          return;
        }
        if (!response.ok) throw new Error('Request failed');
        const body = await response.text();
        if (body !== lastBody) {
          render(JSON.parse(body));
          lastBody = body;
        }
        status.textContent = '';
      } catch (error) {
        status.textContent = UNREACHABLE;
      } finally {
        busy = false;
        if (!document.hidden) timer = setTimeout(refresh, POLL_MILLIS);
      }
    }

    function accentOf(column) {
      return String(((column.accentIndex % ACCENT_COUNT) + ACCENT_COUNT) % ACCENT_COUNT);
    }

    function select(id) {
      selected = id;
      for (const node of board.children) node.classList.toggle('selected', node.dataset.id === id);
      for (const node of picker.children) node.setAttribute('aria-pressed', String(node.dataset.id === id));
    }

    function render(data) {
      const scroll = board.scrollLeft;
      logout.hidden = !data.authRequired;
      board.replaceChildren(...data.columns.map(renderColumn));
      picker.replaceChildren(...data.columns.map(renderPick));
      const ids = data.columns.map(function (column) { return String(column.id); });
      select(ids.includes(selected) ? selected : ids[0]);
      board.scrollLeft = scroll;
    }

    function renderPick(column) {
      const button = element('button', '', column.title + ' (' + column.tasks.length + ')');
      button.type = 'button';
      button.dataset.id = String(column.id);
      button.dataset.accent = accentOf(column);
      button.addEventListener('click', function () { select(button.dataset.id); });
      return button;
    }

    function renderColumn(column) {
      const section = element('section', 'column');
      section.dataset.id = String(column.id);
      section.dataset.accent = accentOf(column);
      section.dataset.done = String(column.isDone);

      const count = column.tasks.length;
      const limit = column.wipLimit;
      const header = element('header');
      header.append(
        element('span', 'dot'),
        element('h2', '', column.title),
        element('span', limit !== null && count > limit ? 'count over' : 'count',
          limit === null ? String(count) : count + '/' + limit)
      );
      section.append(header);

      if (count === 0) section.append(element('p', 'empty', 'No tasks'));
      for (const task of column.tasks) section.append(renderTask(task));
      return section;
    }

    function renderTask(task) {
      const card = element('article', seenTasks.has(task.id) ? 'card' : 'card new');
      seenTasks.add(task.id);
      card.append(element('h3', '', task.title));
      if (task.description) card.append(element('p', 'description', task.description));

      const chips = element('div', 'chips');
      const priority = element('span', 'chip', PRIORITIES[task.priority] || task.priority);
      priority.dataset.priority = task.priority.toLowerCase();
      chips.append(priority);
      if (task.dueDate) chips.append(element('span', 'chip', task.dueDate));
      if (task.effort !== null) chips.append(element('span', 'chip', task.effort + ' pts'));
      for (const tag of task.tags) chips.append(element('span', 'chip', '#' + tag));
      card.append(chips);

      if (task.subtasks.length > 0) card.append(renderSubtasks(task));
      return card;
    }

    function renderSubtasks(task) {
      const details = element('details');
      details.open = openSubtasks.has(task.id);
      details.addEventListener('toggle', function () {
        if (details.open) openSubtasks.add(task.id);
        else openSubtasks.delete(task.id);
      });
      const done = task.subtasks.filter(function (subtask) { return subtask.done; }).length;
      const list = element('ul');
      for (const subtask of task.subtasks) {
        list.append(element('li', subtask.done ? 'done' : '', subtask.title));
      }
      details.append(element('summary', '', done + ' of ' + task.subtasks.length + ' subtasks'), list);
      return details;
    }

    logout.addEventListener('click', async function () {
      try {
        await fetch('/api/logout', { method: 'POST' });
        location.replace('/login');
      } catch (error) {
        status.textContent = UNREACHABLE;
      }
    });

    document.addEventListener('visibilitychange', function () {
      if (document.hidden) clearTimeout(timer);
      else refresh();
    });

    refresh();
  }
})();
