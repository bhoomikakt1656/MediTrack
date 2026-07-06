const API = '/api';

// ---------------- State ----------------
let state = {
  wards: [],
  beds: [],
  doctors: [],
  patients: [],
  admissions: [],
};

// ---------------- Navigation ----------------
document.querySelectorAll('.nav-item').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-item').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById('view-' + btn.dataset.view).classList.add('active');
  });
});

// ---------------- Toasts ----------------
function toast(message, isError = false) {
  const container = document.getElementById('toastContainer');
  const el = document.createElement('div');
  el.className = 'toast' + (isError ? ' error' : '');
  el.textContent = message;
  container.appendChild(el);
  setTimeout(() => el.remove(), 3500);
}

// ---------------- API helper ----------------
async function api(path, options = {}) {
  const res = await fetch(API + path, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new Error(body.message || `Request failed (${res.status})`);
  }
  if (res.status === 204) return null;
  return res.json();
}

// ---------------- Modal ----------------
const modalOverlay = document.getElementById('modalOverlay');
const modalTitle = document.getElementById('modalTitle');
const modalBody = document.getElementById('modalBody');
document.getElementById('modalClose').addEventListener('click', closeModal);
modalOverlay.addEventListener('click', (e) => { if (e.target === modalOverlay) closeModal(); });

function openModal(title, bodyHtml) {
  modalTitle.textContent = title;
  modalBody.innerHTML = bodyHtml;
  modalOverlay.classList.add('open');
}
function closeModal() {
  modalOverlay.classList.remove('open');
  modalBody.innerHTML = '';
}

// ---------------- Data loading ----------------
async function loadAll() {
  const [wards, beds, doctors, patients, admissions] = await Promise.all([
    api('/wards'), api('/beds'), api('/doctors'), api('/patients'), api('/admissions/active'),
  ]);
  state = { wards, beds, doctors, patients, admissions };
  renderDashboard();
  renderBedGrid();
  renderAdmissions();
  renderPatients();
  renderDoctors();
  renderWards();
  populateWardFilter();
}

// ---------------- Dashboard ----------------
async function renderDashboard() {
  const stats = await api('/dashboard/stats');
  const statGrid = document.getElementById('statGrid');
  statGrid.innerHTML = `
    <div class="stat-card"><div class="label">Total Beds</div><div class="value">${stats.totalBeds}</div></div>
    <div class="stat-card accent-teal"><div class="label">Available</div><div class="value">${stats.availableBeds}</div></div>
    <div class="stat-card accent-red"><div class="label">Occupied</div><div class="value">${stats.occupiedBeds}</div></div>
    <div class="stat-card accent-amber"><div class="label">Reserved</div><div class="value">${stats.reservedBeds}</div></div>
    <div class="stat-card accent-blue"><div class="label">Occupancy Rate</div><div class="value">${stats.occupancyRate}%</div></div>
    <div class="stat-card"><div class="label">On-Duty Doctors</div><div class="value">${stats.totalDoctors}</div></div>
  `;

  const wardOccEl = document.getElementById('wardOccupancy');
  wardOccEl.innerHTML = state.wards.map(w => {
    const wardBeds = state.beds.filter(b => b.ward.id === w.id);
    const occupied = wardBeds.filter(b => b.status === 'OCCUPIED').length;
    const pct = wardBeds.length ? Math.round((occupied / wardBeds.length) * 100) : 0;
    return `<div class="ward-row">
      <div class="name">${w.name}</div>
      <div class="bar-track"><div class="bar-fill" style="width:${pct}%"></div></div>
      <div class="pct">${occupied}/${wardBeds.length}</div>
    </div>`;
  }).join('') || '<p class="muted">No wards yet.</p>';
}

function logActivity(text) {
  const feed = document.getElementById('activityFeed');
  if (feed.querySelector('.muted')) feed.innerHTML = '';
  const item = document.createElement('div');
  item.className = 'activity-item';
  const time = new Date().toLocaleTimeString();
  item.innerHTML = `<span>${text}</span><span class="time">${time}</span>`;
  feed.prepend(item);
  while (feed.children.length > 25) feed.removeChild(feed.lastChild);
}

// ---------------- Bed Grid ----------------
function populateWardFilter() {
  const select = document.getElementById('wardFilter');
  const current = select.value;
  select.innerHTML = '<option value="all">All Wards</option>' +
    state.wards.map(w => `<option value="${w.id}">${w.name}</option>`).join('');
  select.value = current || 'all';
}
document.getElementById('wardFilter').addEventListener('change', renderBedGrid);

function renderBedGrid() {
  const filter = document.getElementById('wardFilter').value;
  const grid = document.getElementById('bedGrid');
  const beds = state.beds.filter(b => filter === 'all' || String(b.ward.id) === filter);

  grid.innerHTML = beds.map(bed => {
    const admission = state.admissions.find(a => a.bed.id === bed.id);
    const statusClass = 'status-' + bed.status.toLowerCase();
    return `<div class="bed-card ${statusClass}" data-bed-id="${bed.id}" onclick="onBedClick(${bed.id})">
      <div class="bed-number">${bed.bedNumber}</div>
      <div class="ward-tag">${bed.ward.name}</div>
      <span class="status-pill">${bed.status}</span>
      ${admission ? `<div class="patient-name">👤 ${admission.patient.name}</div>` : ''}
    </div>`;
  }).join('') || '<p class="muted">No beds found.</p>';
}

function onBedClick(bedId) {
  const bed = state.beds.find(b => b.id === bedId);
  if (!bed) return;

  if (bed.status === 'AVAILABLE') {
    openAdmitModal(bed);
  } else if (bed.status === 'OCCUPIED') {
    const admission = state.admissions.find(a => a.bed.id === bedId);
    openBedActionModal(bed, admission);
  } else {
    openStatusChangeModal(bed);
  }
}

function openStatusChangeModal(bed) {
  const options = ['AVAILABLE', 'OCCUPIED', 'RESERVED', 'CLEANING', 'MAINTENANCE']
    .map(s => `<option value="${s}" ${s === bed.status ? 'selected' : ''}>${s}</option>`).join('');
  openModal(`Bed ${bed.bedNumber} — ${bed.ward.name}`, `
    <div class="form-group">
      <label>Status</label>
      <select id="statusSelect">${options}</select>
    </div>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Cancel</button>
      <button class="btn primary" onclick="submitStatusChange(${bed.id})">Update</button>
    </div>
  `);
}

async function submitStatusChange(bedId) {
  const status = document.getElementById('statusSelect').value;
  try {
    await api(`/beds/${bedId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
    toast(`Bed status updated to ${status}`);
    closeModal();
  } catch (e) { toast(e.message, true); }
}

function openBedActionModal(bed, admission) {
  openModal(`Bed ${bed.bedNumber} — Occupied`, `
    <p style="font-size:13.5px; margin-top:0;">Patient: <strong>${admission ? admission.patient.name : 'Unknown'}</strong></p>
    <p style="font-size:13px; color: var(--ink-soft);">${admission ? (admission.diagnosis || 'No diagnosis recorded') : ''}</p>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Close</button>
      ${admission ? `<button class="btn danger" onclick="submitDischarge(${admission.id})">Discharge Patient</button>` : ''}
    </div>
  `);
}

async function submitDischarge(admissionId) {
  try {
    await api(`/admissions/${admissionId}/discharge`, { method: 'POST' });
    toast('Patient discharged, bed is now available');
    closeModal();
  } catch (e) { toast(e.message, true); }
}

function openAdmitModal(bed) {
  const patientOptions = state.patients.map(p => `<option value="${p.id}">${p.name}</option>`).join('');
  const doctorOptions = state.doctors.map(d => `<option value="${d.id}">${d.name} (${d.specialization})</option>`).join('');
  openModal(`Admit to Bed ${bed.bedNumber}`, `
    <div class="form-group">
      <label>Patient</label>
      <select id="admitPatientMode">
        <option value="existing">Existing patient</option>
        <option value="new">New patient</option>
      </select>
    </div>
    <div id="existingPatientBlock" class="form-group">
      <select id="admitPatientId">${patientOptions || '<option disabled>No patients registered</option>'}</select>
    </div>
    <div id="newPatientBlock" style="display:none;">
      <div class="form-group"><label>Full Name</label><input id="newPatientName" type="text" placeholder="Patient name"></div>
      <div class="form-group"><label>Age</label><input id="newPatientAge" type="number" placeholder="Age"></div>
      <div class="form-group"><label>Gender</label>
        <select id="newPatientGender"><option>Male</option><option>Female</option><option>Other</option></select>
      </div>
      <div class="form-group"><label>Phone</label><input id="newPatientPhone" type="text" placeholder="Phone number"></div>
    </div>
    <div class="form-group">
      <label>Attending Doctor</label>
      <select id="admitDoctorId"><option value="">— None —</option>${doctorOptions}</select>
    </div>
    <div class="form-group">
      <label>Diagnosis / Notes</label>
      <textarea id="admitDiagnosis" rows="2" placeholder="Reason for admission"></textarea>
    </div>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Cancel</button>
      <button class="btn primary" onclick="submitAdmit(${bed.id})">Admit Patient</button>
    </div>
  `);
  document.getElementById('admitPatientMode').addEventListener('change', (e) => {
    const isNew = e.target.value === 'new';
    document.getElementById('existingPatientBlock').style.display = isNew ? 'none' : 'block';
    document.getElementById('newPatientBlock').style.display = isNew ? 'block' : 'none';
  });
}

async function submitAdmit(bedId) {
  const mode = document.getElementById('admitPatientMode').value;
  const doctorId = document.getElementById('admitDoctorId').value || null;
  const diagnosis = document.getElementById('admitDiagnosis').value;
  try {
    if (mode === 'existing') {
      const patientId = document.getElementById('admitPatientId').value;
      if (!patientId) { toast('Please select a patient', true); return; }
      await api('/admissions', {
        method: 'POST',
        body: JSON.stringify({ patientId: Number(patientId), bedId, doctorId: doctorId ? Number(doctorId) : null, diagnosis }),
      });
    } else {
      const name = document.getElementById('newPatientName').value.trim();
      if (!name) { toast('Please enter patient name', true); return; }
      await api('/admissions/new-patient', {
        method: 'POST',
        body: JSON.stringify({
          name,
          age: Number(document.getElementById('newPatientAge').value) || 0,
          gender: document.getElementById('newPatientGender').value,
          phone: document.getElementById('newPatientPhone').value,
          bedId, doctorId: doctorId ? Number(doctorId) : null, diagnosis,
        }),
      });
    }
    toast('Patient admitted successfully');
    closeModal();
  } catch (e) { toast(e.message, true); }
}

// ---------------- Admissions ----------------
function renderAdmissions() {
  const tbody = document.querySelector('#admissionsTable tbody');
  tbody.innerHTML = state.admissions.map(a => `
    <tr>
      <td>${a.patient.name}</td>
      <td>${a.bed.bedNumber}</td>
      <td>${a.bed.ward.name}</td>
      <td>${a.doctor ? a.doctor.name : '—'}</td>
      <td>${new Date(a.admissionTime).toLocaleString()}</td>
      <td>${a.diagnosis || '—'}</td>
      <td><button class="btn small danger" onclick="submitDischarge(${a.id})">Discharge</button></td>
    </tr>
  `).join('') || '<tr><td colspan="7" class="muted">No active admissions.</td></tr>';
}

document.getElementById('newAdmissionBtn').addEventListener('click', () => {
  const availableBeds = state.beds.filter(b => b.status === 'AVAILABLE');
  if (!availableBeds.length) { toast('No available beds right now', true); return; }
  const bedOptions = availableBeds.map(b => `<option value="${b.id}">${b.bedNumber} — ${b.ward.name}</option>`).join('');
  openModal('New Admission', `
    <div class="form-group"><label>Select Bed</label><select id="quickBedSelect">${bedOptions}</select></div>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Cancel</button>
      <button class="btn primary" onclick="proceedToAdmit()">Continue</button>
    </div>
  `);
});
function proceedToAdmit() {
  const bedId = Number(document.getElementById('quickBedSelect').value);
  const bed = state.beds.find(b => b.id === bedId);
  openAdmitModal(bed);
}

// ---------------- Patients ----------------
function renderPatients() {
  const tbody = document.querySelector('#patientsTable tbody');
  tbody.innerHTML = state.patients.map(p => `
    <tr><td>${p.name}</td><td>${p.age}</td><td>${p.gender || '—'}</td><td>${p.phone || '—'}</td><td>${p.address || '—'}</td></tr>
  `).join('') || '<tr><td colspan="5" class="muted">No patients registered.</td></tr>';
}
document.getElementById('newPatientBtn').addEventListener('click', () => {
  openModal('Register Patient', `
    <div class="form-group"><label>Full Name</label><input id="pName" type="text"></div>
    <div class="form-group"><label>Age</label><input id="pAge" type="number"></div>
    <div class="form-group"><label>Gender</label><select id="pGender"><option>Male</option><option>Female</option><option>Other</option></select></div>
    <div class="form-group"><label>Phone</label><input id="pPhone" type="text"></div>
    <div class="form-group"><label>Address</label><input id="pAddress" type="text"></div>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Cancel</button>
      <button class="btn primary" onclick="submitNewPatient()">Register</button>
    </div>
  `);
});
async function submitNewPatient() {
  const name = document.getElementById('pName').value.trim();
  if (!name) { toast('Name is required', true); return; }
  try {
    await api('/patients', { method: 'POST', body: JSON.stringify({
      name, age: Number(document.getElementById('pAge').value) || 0,
      gender: document.getElementById('pGender').value,
      phone: document.getElementById('pPhone').value,
      address: document.getElementById('pAddress').value,
    })});
    toast('Patient registered');
    closeModal();
    await loadAll();
  } catch (e) { toast(e.message, true); }
}

// ---------------- Doctors ----------------
function renderDoctors() {
  const grid = document.getElementById('doctorsGrid');
  grid.innerHTML = state.doctors.map(d => `
    <div class="info-card">
      <h3>${d.name}</h3>
      <div class="meta">${d.specialization || '—'}</div>
      <div class="meta">${d.phone || ''}</div>
      <span class="badge ${d.onDuty ? 'on' : 'off'}">${d.onDuty ? 'On Duty' : 'Off Duty'}</span>
    </div>
  `).join('') || '<p class="muted">No doctors added.</p>';
}
document.getElementById('newDoctorBtn').addEventListener('click', () => {
  openModal('Add Doctor', `
    <div class="form-group"><label>Name</label><input id="dName" type="text"></div>
    <div class="form-group"><label>Specialization</label><input id="dSpec" type="text"></div>
    <div class="form-group"><label>Phone</label><input id="dPhone" type="text"></div>
    <div class="form-group"><label>Email</label><input id="dEmail" type="text"></div>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Cancel</button>
      <button class="btn primary" onclick="submitNewDoctor()">Add</button>
    </div>
  `);
});
async function submitNewDoctor() {
  const name = document.getElementById('dName').value.trim();
  if (!name) { toast('Name is required', true); return; }
  try {
    await api('/doctors', { method: 'POST', body: JSON.stringify({
      name, specialization: document.getElementById('dSpec').value,
      phone: document.getElementById('dPhone').value,
      email: document.getElementById('dEmail').value,
      onDuty: true,
    })});
    toast('Doctor added');
    closeModal();
    await loadAll();
  } catch (e) { toast(e.message, true); }
}

// ---------------- Wards ----------------
function renderWards() {
  const grid = document.getElementById('wardsGrid');
  grid.innerHTML = state.wards.map(w => {
    const bedCount = state.beds.filter(b => b.ward.id === w.id).length;
    return `<div class="info-card">
      <h3>${w.name}</h3>
      <div class="meta">${w.type || '—'} · ${w.floor || '—'}</div>
      <div class="meta">${bedCount} beds</div>
    </div>`;
  }).join('') || '<p class="muted">No wards added.</p>';
}
document.getElementById('newWardBtn').addEventListener('click', () => {
  openModal('Add Ward', `
    <div class="form-group"><label>Name</label><input id="wName" type="text"></div>
    <div class="form-group"><label>Type</label><input id="wType" type="text" placeholder="e.g. ICU, GENERAL"></div>
    <div class="form-group"><label>Floor</label><input id="wFloor" type="text"></div>
    <div class="form-actions">
      <button class="btn" onclick="closeModal()">Cancel</button>
      <button class="btn primary" onclick="submitNewWard()">Add</button>
    </div>
  `);
});
async function submitNewWard() {
  const name = document.getElementById('wName').value.trim();
  if (!name) { toast('Name is required', true); return; }
  try {
    await api('/wards', { method: 'POST', body: JSON.stringify({
      name, type: document.getElementById('wType').value, floor: document.getElementById('wFloor').value,
    })});
    toast('Ward added');
    closeModal();
    await loadAll();
  } catch (e) { toast(e.message, true); }
}

// ---------------- WebSocket (real-time) ----------------
function connectWebSocket() {
  const socket = new SockJS('/ws');
  const stompClient = Stomp.over(socket);
  stompClient.debug = null; // silence console noise

  stompClient.connect({}, () => {
    document.getElementById('connDot').classList.add('live');
    document.getElementById('connText').textContent = 'Live';

    stompClient.subscribe('/topic/beds', async (message) => {
      const update = JSON.parse(message.body);
      logActivity(`${update.eventType}: Bed ${update.bedNumber} (${update.wardName}) → ${update.status}${update.patientName ? ' — ' + update.patientName : ''}`);
      await loadAll();
      const card = document.querySelector(`.bed-card[data-bed-id="${update.bedId}"]`);
      if (card) {
        card.classList.add('pulse-update');
        setTimeout(() => card.classList.remove('pulse-update'), 1000);
      }
    });
  }, () => {
    document.getElementById('connDot').classList.remove('live');
    document.getElementById('connText').textContent = 'Reconnecting...';
    setTimeout(connectWebSocket, 3000);
  });
}

// ---------------- Init ----------------
loadAll().catch(e => toast('Failed to load data: ' + e.message, true));
connectWebSocket();
