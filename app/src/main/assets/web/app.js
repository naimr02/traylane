'use strict';

(function () {
  const THEME_KEY = 'traylane-theme';
  const THEMES = ['auto', 'light', 'dark'];
  const PRIORITIES = { URGENT: 'Urgent', HIGH: 'High', MEDIUM: 'Medium', LOW: 'Low' };
  const ACCENT_COUNT = 10;
  const SILENCE_MILLIS = 40000;
  const RETRY_MILLIS = 3000;
  const TOAST_MILLIS = 3500;
  const UNREACHABLE = "Can't reach your phone. Check that Web access is still on.";
  const ERRORS = {
    read_only: 'Editing is turned off on the phone.',
    not_found: 'That task is no longer on the board.',
    invalid_title: 'Enter a title of up to 200 characters.',
    invalid_description: 'The description is too long.',
    invalid_columnId: 'That stage no longer exists.',
    invalid_dueDate: 'The due date is too long.',
    invalid_tags: 'Use up to 20 tags of up to 40 characters each.',
    invalid_subtasks: 'Use up to 100 subtasks, each with a title.'
  };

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

  async function send(method, path, body) {
    const options = { method: method };
    if (body) {
      options.headers = { 'Content-Type': 'application/json' };
      options.body = JSON.stringify(body);
    }
    try {
      const response = await fetch(path, options);
      if (response.ok) return null;
      if (response.status === 401) location.replace('/login');
      const reply = await response.json();
      return ERRORS[reply.error] || "Couldn't save the change.";
    } catch (error) {
      return UNREACHABLE;
    }
  }

  function startBoard() {
    const board = byId('board');
    const picker = byId('picker');
    const status = byId('status');
    const logout = byId('logout');
    const mode = byId('mode');
    const create = byId('create');
    const toast = byId('toast');
    const seenTasks = new Set();
    const openSubtasks = new Set();
    const marker = element('div', 'drop-marker');
    const editor = startEditor(showToast);
    let current = null;
    let selected = null;
    let toastTimer = null;
    let dragged = null;
    let waiting = null;

    startStream(function (data) {
      // Rebuilding the board would end a drag, so an update that lands during one waits.
      if (dragged) waiting = data;
      else render(data);
    }, function (message) {
      status.textContent = message;
    });

    function showToast(message) {
      clearTimeout(toastTimer);
      toast.textContent = message;
      toastTimer = setTimeout(function () { toast.textContent = ''; }, TOAST_MILLIS);
    }

    async function apply(method, path, body, success) {
      const problem = await send(method, path, body);
      if (problem || success) showToast(problem || success);
      return !problem;
    }

    function accentOf(column) {
      return String(((column.accentIndex % ACCENT_COUNT) + ACCENT_COUNT) % ACCENT_COUNT);
    }

    function select(id) {
      selected = id;
      for (const node of board.children) node.classList.toggle('selected', node.dataset.id === id);
      for (const node of picker.children) node.setAttribute('aria-pressed', String(node.dataset.id === id));
    }

    function cards() {
      return Array.from(board.querySelectorAll('.card'));
    }

    function render(data) {
      const scroll = board.scrollLeft;
      const before = new Map(cards().map(function (card) { return [card.dataset.id, card.getBoundingClientRect()]; }));
      const focused = document.activeElement && document.activeElement.dataset.key;

      current = data;
      logout.hidden = !data.authRequired;
      create.hidden = data.readOnly || data.columns.length === 0;
      mode.hidden = false;
      mode.textContent = data.readOnly ? 'Read-only' : 'Full edit';
      board.replaceChildren(...data.columns.map(renderColumn));
      picker.replaceChildren(...data.columns.map(renderPick));
      const ids = data.columns.map(function (column) { return String(column.id); });
      select(ids.includes(selected) ? selected : ids[0]);
      board.scrollLeft = scroll;
      if (focused) restoreFocus(focused);
      slide(before);
      editor.refresh(data);
    }

    function restoreFocus(key) {
      const nodes = Array.from(document.querySelectorAll('[data-key]'));
      const find = function (wanted) {
        return nodes.find(function (node) { return node.dataset.key === wanted && !node.disabled; });
      };
      const target = find(key) || find(key.split(':')[0] + ':title');
      if (target) target.focus({ preventScroll: true });
    }

    // Moves each card from where it was to where it now is.
    function slide(before) {
      if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
      const spring = getComputedStyle(document.documentElement).getPropertyValue('--spring').trim();
      for (const card of cards()) {
        const from = before.get(card.dataset.id);
        const to = card.getBoundingClientRect();
        if (!from || !from.width || !to.width) continue;
        const x = from.left - to.left;
        const y = from.top - to.top;
        if (Math.abs(x) < 1 && Math.abs(y) < 1) continue;
        card.animate(
          [{ transform: 'translate(' + x + 'px, ' + y + 'px)' }, { transform: 'none' }],
          { duration: 500, easing: spring }
        );
      }
    }

    function renderPick(column) {
      const button = element('button', '', column.title + ' (' + column.tasks.length + ')');
      button.type = 'button';
      button.dataset.id = String(column.id);
      button.dataset.key = 'pick' + column.id + ':title';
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
      column.tasks.forEach(function (task, index) { section.append(renderTask(task, column, index)); });
      return section;
    }

    function renderTask(task, column, index) {
      const card = element('article', seenTasks.has(task.id) ? 'card' : 'card new');
      seenTasks.add(task.id);
      card.dataset.id = String(task.id);

      const heading = element('h3', '', current.readOnly ? task.title : undefined);
      if (!current.readOnly) {
        const title = keyedButton(task, 'title', task.title);
        title.className = 'title';
        title.addEventListener('click', function () { editor.open(current, column, task); });
        heading.append(title);
        card.draggable = true;
      }
      card.append(heading);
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
      if (!current.readOnly) card.append(renderActions(task, column, index));
      return card;
    }

    function keyedButton(task, action, text) {
      const button = element('button', '', text);
      button.type = 'button';
      button.dataset.key = task.id + ':' + action;
      return button;
    }

    function renderActions(task, column, index) {
      const columns = current.columns;
      const at = columns.indexOf(column);
      const row = element('div', 'actions');

      function add(action, symbol, label, target, position) {
        const button = keyedButton(task, action, symbol);
        button.setAttribute('aria-label', label + ': ' + task.title);
        button.title = label;
        button.disabled = !target || position < 0 || (target === column && position >= column.tasks.length);
        button.addEventListener('click', function () { move(task, column, target, position); });
        row.append(button);
      }

      const previous = columns[at - 1];
      const next = columns[at + 1];
      add('previous', '\u2190', previous ? 'Move to ' + previous.title : 'Move to previous stage', previous, 0);
      add('up', '\u2191', 'Move up', column, index - 1);
      add('down', '\u2193', 'Move down', column, index + 1);
      add('next', '\u2192', next ? 'Move to ' + next.title : 'Move to next stage', next, 0);
      return row;
    }

    function move(task, from, to, position) {
      const success = from.id === to.id ? null : 'Moved to ' + to.title;
      return apply('POST', '/api/tasks/' + task.id + '/move', { columnId: to.id, position: position }, success);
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
      task.subtasks.forEach(function (subtask, index) {
        const item = element('li', subtask.done ? 'done' : '');
        const label = element('label');
        const box = element('input');
        box.type = 'checkbox';
        box.checked = subtask.done;
        box.disabled = current.readOnly;
        box.dataset.key = task.id + ':subtask' + index;
        box.addEventListener('change', async function () {
          const saved = await apply('POST', '/api/tasks/' + task.id + '/subtasks', { id: subtask.id, done: box.checked });
          if (!saved) box.checked = subtask.done;
        });
        label.append(box, element('span', '', subtask.title));
        item.append(label);
        list.append(item);
      });
      const summary = element('summary', '', done + ' of ' + task.subtasks.length + ' subtasks');
      summary.dataset.key = task.id + ':subtasks';
      details.append(summary, list);
      return details;
    }

    function dropTarget(event) {
      const section = event.target instanceof Element && event.target.closest('.column');
      if (!section) return null;
      const others = Array.from(section.querySelectorAll('.card')).filter(function (card) {
        return card.dataset.id !== String(dragged.task.id);
      });
      const after = others.findIndex(function (card) {
        const box = card.getBoundingClientRect();
        return event.clientY < box.top + box.height / 2;
      });
      return { section: section, before: others[after] || null, position: after === -1 ? others.length : after };
    }

    board.addEventListener('dragstart', function (event) {
      const card = event.target instanceof Element && event.target.closest('.card');
      if (!card || !current || current.readOnly) return;
      for (const column of current.columns) {
        const task = column.tasks.find(function (item) { return String(item.id) === card.dataset.id; });
        if (task) dragged = { task: task, column: column };
      }
      event.dataTransfer.effectAllowed = 'move';
      event.dataTransfer.setData('text/plain', '');
      card.classList.add('dragging');
    });

    board.addEventListener('dragover', function (event) {
      const target = dragged && dropTarget(event);
      if (!target) return;
      event.preventDefault();
      event.dataTransfer.dropEffect = 'move';
      target.section.insertBefore(marker, target.before);
    });

    board.addEventListener('drop', function (event) {
      const target = dragged && dropTarget(event);
      if (!target) return;
      event.preventDefault();
      const to = current.columns.find(function (column) { return String(column.id) === target.section.dataset.id; });
      const same = to.id === dragged.column.id && dragged.column.tasks.indexOf(dragged.task) === target.position;
      if (!same) move(dragged.task, dragged.column, to, target.position);
    });

    board.addEventListener('dragend', function (event) {
      dragged = null;
      marker.remove();
      if (event.target instanceof Element) event.target.classList.remove('dragging');
      if (waiting) {
        const data = waiting;
        waiting = null;
        render(data);
      }
    });

    create.addEventListener('click', function () {
      const column = current.columns.find(function (item) { return String(item.id) === selected; });
      const wide = getComputedStyle(picker).display === 'none';
      editor.open(current, wide ? current.columns[0] : column, null);
    });

    logout.addEventListener('click', async function () {
      if (await apply('POST', '/api/logout')) location.replace('/login');
    });
  }

  // Keeps one event stream open and replaces it when it goes quiet.
  function startStream(onBoard, onStatus) {
    let source = null;
    let silence = null;
    let warning = null;

    function connect() {
      if (source) source.close();
      source = new EventSource('/api/events');
      source.onmessage = function (event) {
        clearTimeout(warning);
        warning = null;
        onStatus('');
        heard();
        onBoard(JSON.parse(event.data));
      };
      source.addEventListener('ping', heard);
      source.onerror = function () {
        // Short drops recover on their own, so the warning waits a moment.
        if (!warning) warning = setTimeout(function () { onStatus(UNREACHABLE); }, 1500);
        if (source.readyState === EventSource.CLOSED) recover();
      };
      heard();
    }

    function heard() {
      clearTimeout(silence);
      silence = setTimeout(connect, SILENCE_MILLIS);
    }

    // The stream cannot report why it was refused, so an ordinary request finds out.
    async function recover() {
      clearTimeout(silence);
      try {
        const response = await fetch('/api/board', { cache: 'no-store' });
        if (response.status === 401) {
          location.replace('/login');
          return;
        }
      } catch (error) {
        // Still unreachable.
      }
      setTimeout(connect, RETRY_MILLIS);
    }

    connect();
  }

  function startEditor(showToast) {
    const dialog = byId('editor');
    const form = byId('editor-form');
    const fields = byId('editor-fields');
    const message = byId('editor-message');
    const title = byId('edit-title');
    const description = byId('edit-description');
    const stage = byId('edit-stage');
    const due = byId('edit-due');
    const dueDate = byId('edit-due-date');
    const tags = byId('edit-tags');
    const subtasks = byId('edit-subtasks');
    const newSubtask = byId('edit-new-subtask');
    const remove = byId('edit-delete');
    const save = byId('edit-save');
    let taskId = null;
    let original = null;
    let blocked = false;
    let busy = false;

    function open(data, column, task) {
      taskId = task ? task.id : null;
      byId('editor-heading').textContent = task ? 'Edit task' : 'New task';
      message.textContent = '';
      title.value = task ? task.title : '';
      description.value = task ? task.description : '';
      fillStages(data, column.id);
      check('priority', task ? task.priority : 'MEDIUM');
      check('effort', task && task.effort !== null ? String(task.effort) : '');
      due.value = task ? task.dueDate : '';
      dueDate.value = '';
      tags.value = task ? task.tags.join(', ') : '';
      subtasks.replaceChildren(...(task ? task.subtasks : []).map(subtaskRow));
      newSubtask.value = '';
      remove.hidden = !task;
      resetDelete();
      setBlocked('');
      original = values();
      dialog.showModal();
      if (!task) title.focus();
    }

    function fillStages(data, chosen) {
      stage.replaceChildren(...data.columns.map(function (column) {
        const option = element('option', '', column.title);
        option.value = String(column.id);
        return option;
      }));
      stage.value = String(chosen);
    }

    function check(name, value) {
      for (const input of form.elements[name]) input.checked = input.value === value;
    }

    function subtaskRow(subtask) {
      const row = element('li');
      const done = element('input');
      done.type = 'checkbox';
      done.checked = subtask.done;
      done.setAttribute('aria-label', 'Done');
      const text = element('input');
      text.type = 'text';
      text.maxLength = 200;
      text.value = subtask.title;
      text.setAttribute('aria-label', 'Subtask');
      const drop = element('button', 'button small', 'Remove');
      drop.type = 'button';
      drop.addEventListener('click', function () {
        row.remove();
        newSubtask.focus();
      });
      if (subtask.id) row.dataset.id = subtask.id;
      row.append(done, text, drop);
      return row;
    }

    function addSubtask() {
      const text = newSubtask.value.trim();
      if (text) subtasks.append(subtaskRow({ title: text, done: false }));
      newSubtask.value = '';
    }

    function values() {
      const effort = form.querySelector('input[name="effort"]:checked');
      const priority = form.querySelector('input[name="priority"]:checked');
      const result = {
        columnId: Number(stage.value),
        title: title.value.trim(),
        description: description.value,
        priority: priority ? priority.value : 'MEDIUM',
        dueDate: due.value.trim(),
        tags: Array.from(new Set(tags.value.split(',').map(function (tag) { return tag.trim(); }).filter(Boolean))),
        subtasks: Array.from(subtasks.children).map(function (row) {
          const item = {
            title: row.querySelector('input[type="text"]').value.trim(),
            done: row.querySelector('input[type="checkbox"]').checked
          };
          if (row.dataset.id) item.id = row.dataset.id;
          return item;
        }).filter(function (item) { return item.title; })
      };
      // An effort from an imported backup may match none of the choices; it then stays as it is.
      if (effort) result.effort = effort.value ? Number(effort.value) : null;
      return result;
    }

    // Only the fields changed here are sent, so edits made on the phone meanwhile survive.
    function changes(next) {
      const changed = {};
      for (const name of Object.keys(next)) {
        if (JSON.stringify(next[name]) !== JSON.stringify(original[name])) changed[name] = next[name];
      }
      return changed;
    }

    function setBlocked(reason) {
      blocked = Boolean(reason);
      if (reason || fields.disabled) message.textContent = reason;
      fields.disabled = blocked;
      save.disabled = blocked || busy;
      remove.disabled = blocked || busy;
    }

    function setBusy(value) {
      busy = value;
      save.disabled = blocked || busy;
      remove.disabled = blocked || busy;
    }

    function resetDelete() {
      remove.textContent = 'Delete';
      remove.classList.remove('confirm');
    }

    function refresh(data) {
      if (!dialog.open) return;
      const exists = taskId === null || data.columns.some(function (column) {
        return column.tasks.some(function (task) { return task.id === taskId; });
      });
      if (!exists) setBlocked(ERRORS.not_found);
      else setBlocked(data.readOnly ? ERRORS.read_only : '');
    }

    async function submit(method, path, body, success) {
      setBusy(true);
      const problem = await send(method, path, body);
      setBusy(false);
      if (problem) {
        message.textContent = problem;
        message.scrollIntoView({ block: 'nearest' });
        return;
      }
      dialog.close();
      showToast(success);
    }

    form.addEventListener('submit', function (event) {
      event.preventDefault();
      if (blocked || busy) return;
      addSubtask();
      const next = values();
      if (!next.title) {
        message.textContent = ERRORS.invalid_title;
        title.focus();
        return;
      }
      if (taskId === null) {
        submit('POST', '/api/tasks', next, 'Task created');
        return;
      }
      const changed = changes(next);
      if (Object.keys(changed).length === 0) dialog.close();
      else submit('PATCH', '/api/tasks/' + taskId, changed, 'Task saved');
    });

    remove.addEventListener('click', function () {
      if (remove.classList.contains('confirm')) {
        submit('DELETE', '/api/tasks/' + taskId, null, 'Task deleted');
        return;
      }
      remove.textContent = 'Delete for good?';
      remove.classList.add('confirm');
    });
    remove.addEventListener('blur', resetDelete);

    byId('edit-cancel').addEventListener('click', function () { dialog.close(); });
    byId('edit-add-subtask').addEventListener('click', function () {
      addSubtask();
      newSubtask.focus();
    });
    newSubtask.addEventListener('keydown', function (event) {
      if (event.key !== 'Enter' || event.isComposing) return;
      event.preventDefault();
      addSubtask();
    });
    for (const button of form.querySelectorAll('[data-due]')) {
      button.addEventListener('click', function () { due.value = button.dataset.due; });
    }
    dueDate.addEventListener('change', function () {
      if (!dueDate.value) return;
      const date = new Date(dueDate.value + 'T00:00');
      const options = { month: 'short', day: 'numeric' };
      if (date.getFullYear() !== new Date().getFullYear()) options.year = 'numeric';
      // The phone reads these English month formats in every language.
      due.value = date.toLocaleDateString('en-US', options);
    });

    return { open: open, refresh: refresh };
  }
})();
