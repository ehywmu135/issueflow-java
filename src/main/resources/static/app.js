// Small client for the IssueFlow REST API. No framework and no build step.
'use strict';

const STATUSES = ['TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE'];
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const TYPES = ['BUG', 'FEATURE', 'TECHNICAL'];

const $ = id => document.getElementById(id);
const label = value => {
  const text = value.replaceAll('_', ' ').toLowerCase();
  return value === 'TODO' ? 'To do' : text[0].toUpperCase() + text.slice(1);
};

const state = { token: sessionStorage.getItem('token'), me: null, users: [], projectId: null, tab: 'board' };

// Builds an element. Text is always added as text nodes, so visitor input is never run as HTML.
function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children.flat().filter(child => child !== null));
  return node;
}

// ---------- API ----------

async function request(method, path, body) {
  const headers = {};
  if (state.token) headers.Authorization = 'Bearer ' + state.token;
  if (body && !(body instanceof FormData)) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(body);
  }
  const response = await fetch(path, { method, headers, body });
  if (response.status === 401) {
    showLogin();
    throw new Error('Please log in again.');
  }
  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    throw new Error(error.message || 'Request failed (' + response.status + ')');
  }
  return response;
}

async function api(method, path, body) {
  const text = await (await request(method, path, body)).text();
  return text ? JSON.parse(text) : null;
}

const toastBox = $('toast'); // kept in a variable because it moves in and out of the dialog
let toastTimer;
function toast(message, isError = false) {
  toastBox.textContent = message;
  toastBox.className = isError ? 'error' : '';
  // A modal dialog covers the page, so show the message inside it while it is open
  ($('dialog').open ? $('dialog') : document.body).append(toastBox);
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { toastBox.textContent = ''; }, 4500);
}

// Runs an action and shows the server's own error message if it fails
const run = action => async event => {
  event?.preventDefault();
  try {
    await action(event);
  } catch (error) {
    toast(error.message, true);
  }
};

// ---------- Session ----------

function showLogin() {
  state.token = null;
  sessionStorage.removeItem('token');
  closeDialog();
  $('app').hidden = true;
  $('login').hidden = false;
}

async function start() {
  state.me = await api('GET', '/auth/me');
  state.users = await api('GET', '/users');
  $('me').textContent = state.me.fullName + ' (' + label(state.me.role) + ')';
  await loadProjects();
  $('login').hidden = true;
  $('app').hidden = false;
  await render();
}

async function loadProjects() {
  const projects = await api('GET', '/projects');
  if (!projects.some(p => p.id === state.projectId)) state.projectId = projects[0]?.id ?? null;
  $('project').replaceChildren(...projects.map(p =>
    el('option', { value: p.id, textContent: p.name, selected: p.id === state.projectId })));
}

const userName = id => state.users.find(u => u.id === id)?.fullName ?? 'Unassigned';

// ---------- Views ----------

const views = { board, workload, audit, deleted };
let renderId = 0;

async function render() {
  const id = ++renderId;
  document.querySelectorAll('nav button').forEach(b => b.classList.toggle('active', b.dataset.tab === state.tab));
  let content;
  if (state.projectId === null) {
    content = [el('p', { textContent: 'There are no projects right now. The sample data comes back on the hour.' })];
  } else {
    try {
      content = await views[state.tab]();
    } catch (error) {
      content = [el('p', { textContent: error.message })];
    }
  }
  if (id === renderId) $('view').replaceChildren(...content); // ignore results of an older tab
}

async function board() {
  const tickets = await api('GET', '/tickets?projectId=' + state.projectId);
  const file = el('input', { type: 'file', accept: '.csv', hidden: true, onchange: run(importCsv) });
  return [
    el('div', { className: 'row' },
      el('button', { className: 'primary', textContent: 'New ticket', onclick: newTicket }),
      el('button', { textContent: 'Export CSV', onclick: run(exportCsv) }),
      el('button', { textContent: 'Import CSV', onclick: () => file.click() }), file),
    el('div', { className: 'board' }, STATUSES.map(status => {
      const column = tickets.filter(t => t.status === status);
      return el('div', { className: 'column' },
        el('h3', { textContent: label(status) + ' (' + column.length + ')' }),
        column.map(card));
    }))
  ];
}

function badges(ticket) {
  return el('span', { className: 'row' },
    el('span', { className: 'badge ' + ticket.priority, textContent: label(ticket.priority) }),
    el('span', { className: 'badge', textContent: label(ticket.type) }),
    ticket.isOverdue ? el('span', { className: 'badge overdue', textContent: 'Overdue' }) : null);
}

function card(ticket) {
  return el('button', { className: 'card', onclick: run(() => openTicket(ticket.id)) },
    el('span', { textContent: ticket.title }), badges(ticket),
    el('span', { className: 'muted', textContent: userName(ticket.assigneeId) }));
}

function table(headings, rows) {
  return el('div', { className: 'scroll' }, el('table', {},
    el('thead', {}, el('tr', {}, headings.map(h => el('th', { textContent: h })))),
    el('tbody', {}, rows.map(row => el('tr', {}, row.map(cell => el('td', {}, cell)))))));
}

async function workload() {
  const rows = await api('GET', '/projects/' + state.projectId + '/workload');
  return [
    el('p', { className: 'muted', textContent: 'A new ticket without an assignee goes to the developer with the fewest open tickets.' }),
    table(['Developer', 'Open tickets'], rows.map(r => [userName(r.userId), String(r.openTicketCount)]))
  ];
}

async function audit() {
  const logs = await api('GET', '/audit-logs');
  return [
    el('p', { className: 'muted', textContent: 'The latest 100 changes, including those made automatically by the system.' }),
    table(['Time', 'Action', 'Item', 'By'], logs.sort((a, b) => b.id - a.id).slice(0, 100).map(l => [
      l.timestamp.slice(0, 19).replace('T', ' '),
      label(l.action),
      label(l.entityType) + ' #' + l.entityId,
      l.actor === 'SYSTEM' ? 'System' : userName(l.performedBy)
    ]))
  ];
}

async function deleted() {
  const tickets = await api('GET', '/tickets/deleted?projectId=' + state.projectId);
  if (!tickets.length) return [el('p', { textContent: 'No deleted tickets. Delete one from the board and it will appear here.' })];
  return [table(['Ticket', ''], tickets.map(t => [
    t.title,
    el('button', { textContent: 'Restore', onclick: run(async () => {
      await api('POST', '/tickets/' + t.id + '/restore');
      toast('Ticket restored');
      await render();
    }) })
  ]))];
}

// ---------- CSV ----------

async function exportCsv() {
  const response = await request('GET', '/tickets/export?projectId=' + state.projectId);
  const url = URL.createObjectURL(await response.blob());
  el('a', { href: url, download: 'tickets.csv' }).click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

async function importCsv(event) {
  const form = new FormData();
  form.append('file', event.target.files[0]);
  form.append('projectId', state.projectId);
  const result = await api('POST', '/tickets/import', form);
  toast(result.created + ' tickets imported, ' + result.failed + ' failed');
  await render();
}

// ---------- Dialogs ----------

function openDialog(content) {
  if (!$('dialog').open) $('dialog').showModal();
  $('dialog').replaceChildren(content, toastBox);
}

function closeDialog() {
  if ($('dialog').open) $('dialog').close();
}

// Moves the message back to the page so it stays visible after the dialog closes
$('dialog').addEventListener('close', () => document.body.append(toastBox));

const field = (text, control) => el('label', {}, text, control);
const select = (name, options) => el('select', { name }, options.map(([value, text]) => el('option', { value, textContent: text })));

function newTicket() {
  openDialog(el('form', { onsubmit: run(async event => {
    const data = Object.fromEntries(new FormData(event.target));
    const ticket = await api('POST', '/tickets', {
      ...data, status: 'TODO', projectId: state.projectId, assigneeId: data.assigneeId ? Number(data.assigneeId) : null
    });
    closeDialog();
    toast('Ticket created and assigned to ' + userName(ticket.assigneeId));
    await render();
  }) },
    el('h2', { textContent: 'New ticket' }),
    field('Title', el('input', { name: 'title', required: true, maxLength: 200 })),
    field('Description', el('textarea', { name: 'description', rows: 3, maxLength: 2000 })),
    field('Priority', select('priority', PRIORITIES.map(p => [p, label(p)]))),
    field('Type', select('type', TYPES.map(t => [t, label(t)]))),
    field('Assignee', select('assigneeId', [['', 'Assign automatically'],
      ...state.users.filter(u => u.role === 'DEVELOPER').map(u => [u.id, u.fullName])])),
    el('div', { className: 'row' },
      el('button', { className: 'primary', textContent: 'Create ticket' }),
      el('button', { type: 'button', textContent: 'Cancel', onclick: closeDialog }))));
}

async function openTicket(id) {
  const [ticket, comments, blockers] = await Promise.all([
    api('GET', '/tickets/' + id),
    api('GET', '/tickets/' + id + '/comments'),
    api('GET', '/tickets/' + id + '/dependencies')
  ]);
  const next = STATUSES[STATUSES.indexOf(ticket.status) + 1];

  openDialog(el('div', { className: 'stack' },
    el('h2', { textContent: ticket.title }),
    badges(ticket),
    ticket.description ? el('p', { textContent: ticket.description }) : null,
    el('p', { className: 'muted', textContent: label(ticket.status) + ' · ' + userName(ticket.assigneeId)
      + (ticket.dueDate ? ' · Due ' + ticket.dueDate.slice(0, 10) : '') }),
    blockers.length ? el('p', { textContent: 'Blocked by: ' + blockers.map(b => b.title + ' (' + label(b.status) + ')').join(', ') }) : null,
    el('div', { className: 'row' },
      next ? el('button', { className: 'primary', textContent: 'Move to ' + label(next).toLowerCase(), onclick: run(async () => {
        await api('PATCH', '/tickets/' + id, { status: next });
        await render();
        await openTicket(id);
      }) }) : null,
      el('button', { textContent: 'Delete', onclick: run(async () => {
        await api('DELETE', '/tickets/' + id);
        closeDialog();
        toast('Ticket deleted. An admin can restore it.');
        await render();
      }) }),
      el('button', { textContent: 'Close', onclick: closeDialog })),
    el('h3', { textContent: 'Comments' }),
    comments.map(c => el('div', { className: 'comment' },
      el('div', { className: 'muted', textContent: userName(c.authorId) }), el('p', { textContent: c.content }))),
    el('form', { onsubmit: run(async event => {
      const content = new FormData(event.target).get('content');
      await api('POST', '/tickets/' + id + '/comments', { authorId: state.me.id, content });
      await openTicket(id);
    }) },
      field('Add a comment', el('input', { name: 'content', required: true, maxLength: 1000, placeholder: 'Mention someone with @dana' })),
      el('div', {}, el('button', { textContent: 'Post comment' })))));
}

// ---------- Wiring ----------

document.querySelectorAll('[data-user]').forEach(button => {
  button.onclick = run(async () => {
    const login = await api('POST', '/auth/login', { username: button.dataset.user, password: 'demo1234' });
    state.token = login.accessToken;
    sessionStorage.setItem('token', state.token);
    state.tab = 'board';
    await start();
  });
});
document.querySelectorAll('nav button').forEach(button => {
  button.onclick = run(() => { state.tab = button.dataset.tab; return render(); });
});
$('project').onchange = run(event => { state.projectId = Number(event.target.value); return render(); });
$('logout').onclick = run(async () => { await api('POST', '/auth/logout'); showLogin(); });

if (state.token) start().catch(showLogin); else showLogin();
