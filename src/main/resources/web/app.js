const el = id => document.getElementById(id);
const number = value => Number(value).toLocaleString('en-US');
const money = value => 'KES ' + number(value);
const month = value => new Date(value + '-01T00:00:00Z').toLocaleDateString('en-US', {
  month: 'short', year: 'numeric', timeZone: 'UTC'
});

// Keep only the latest request for each view.
const active = {};
async function request(endpoint, params, target, render) {
  active[endpoint]?.abort();
  const controller = new AbortController();
  active[endpoint] = controller;
  target.className = '';
  target.textContent = 'Calculating…';
  try {
    const url = '/api/' + endpoint + '?' + new URLSearchParams(params);
    const response = await fetch(url, {signal: controller.signal});
    const data = await response.json();
    if (!response.ok || data.error) throw new Error(data.error || 'Request failed.');
    if (!controller.signal.aborted) render(data);
  } catch (error) {
    if (controller.signal.aborted) return;
    target.className = 'error';
    target.textContent = error instanceof TypeError || error instanceof SyntaxError
      ? 'Could not reach the FeeWise API. Check the Java server and try again.'
      : error.message;
  }
}

function renderHistory(rows) {
  if (!rows.length) {
    el('report').textContent = 'No transactions found.';
    return;
  }
  const total = key => rows.reduce((sum, row) => sum + row[key], 0);
  const stats = [
    ['Estimated fee savings', 'monetarySavings'], ['Original fees', 'originalFees'],
    ['Optimized fees', 'optimizedFees'], ['Net benefit', 'netBenefit']
  ];
  el('report').innerHTML = `<div class="hero">
    <small>${month(rows[0].month)} – ${month(rows.at(-1).month)} ·
      ${number(total('transactionCount'))} transactions · ${money(total('totalTransactionValue'))} in payments</small>
    <div class="stats">${stats.map(([label,key]) =>
      `<div><small>${label}</small><b>${money(total(key))}</b></div>`).join('')}</div>
    </div>`;

  const peak = Math.max(1, ...rows.map(row => row.originalFees));
  function bar(value, color, label) {
    return `<div class="bar" aria-label="${label} ${money(value)}">
      <div class="track"><i class="${color}" style="width:${100*value/peak}%"></i></div>
      ${money(value)}</div>`;
  }
  el('chart').innerHTML = rows.map(row =>
    `<div class="group"><b>${month(row.month)}</b>
      ${bar(row.originalFees, '', 'Original')}
      ${bar(row.optimizedFees, 'green', 'Optimized')}</div>`).join('');

  const columns = ['transactionCount','totalTransactionValue','originalFees','optimizedFees',
                   'monetarySavings','totalEffortCost','netBenefit'];
  function cells(row) {
    return columns.map(key => `<td>${number(row ? row[key] : total(key))}</td>`).join('');
  }
  el('details').innerHTML = `<section><h2>Monthly breakdown · KES</h2>
    <table><thead><tr><th>Month</th><th>Payments</th><th>Value</th><th>Original fees</th>
    <th>Optimized fees</th><th>Fee savings</th><th>Effort cost</th><th>Net benefit</th></tr></thead>
    <tbody>${rows.map(row => `<tr><td>${month(row.month)}</td>${cells(row)}</tr>`).join('')}</tbody>
    <tfoot><tr><th>Total</th>${cells()}</tr></tfoot></table></section>`;
}

function renderPlan(data) {
  const parts = data.transfers.map(value => `<span class="chip">${money(value)}</span>`).join(' + ');
  const line = (label, value, cls='') => `<div class="line ${cls}">${label}<b>${money(value)}</b></div>`;
  el('plan').innerHTML = `<b>${data.numberOfTransfers === 1 ? 'One transfer is optimal' :
    data.numberOfTransfers + ' transfers'}</b><div class="parts">${parts}</div>
    ${line('Original fee', data.originalFee)}
    ${line('Optimized fees', data.optimizedFees)}
    ${line('Fee savings', data.monetarySavings)}
    ${line('Effort cost', data.totalEffortCost)}
    ${line('Net benefit', data.netBenefit, 'net')}`;
}

// Both views use the same preferences. Java selects the payment plan.
function update(event) {
  event?.preventDefault();
  if (!el('controls').reportValidity()) return;
  const prefs = {maxTransfers: el('limit').value, effortCost: el('effort').value};
  el('chart').replaceChildren();
  el('details').replaceChildren();
  request('analyze', {...prefs, profile: el('profile').value}, el('report'), renderHistory);
  if (el('planner').checkValidity()) {
    request('optimize', {...prefs, amount: el('amount').value}, el('plan'), renderPlan);
  } else {
    active.optimize?.abort();
    el('plan').textContent = 'Enter a whole amount from 1 to 250,000 KES.';
  }
}
el('controls').addEventListener('submit', update);
el('planner').addEventListener('submit', update);
el('profile').addEventListener('change', update);
update();
