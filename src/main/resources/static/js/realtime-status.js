document.addEventListener('DOMContentLoaded', () => {
    const counterEl = document.getElementById('rtCounterText');
    const modeLabelEl = document.getElementById('rtModeLabel');
    const toggleModeBtn = document.getElementById('rtToggleModeBtn');
    const openTeamBtn = document.getElementById('openTeamModalBtn');
    const closeTeamBtn = document.getElementById('closeTeamModalBtn');
    const teamModal = document.getElementById('teamStatusModal');
    const teamListEl = document.getElementById('teamStatusList');

    if (!counterEl || !modeLabelEl) {
        return;
    }

    let latestSelf = {
        status: 'BEFORE_WORK',
        workMinutes: 0,
        totalBreakMinutes: 0,
        currentSessionBreakMinutes: 0,
        clockInTime: null,
        breakStartTime: null
    };
    let previousStatus = null;
    let showBreakMode = false;

    const STATUS_LABEL = {
        BEFORE_WORK: '未出勤',
        WORKING: '出勤中',
        BREAKING: '休憩中',
        LEFT: '退勤済'
    };

    function formatMinutes(mins) {
        const safe = Math.max(0, Number(mins) || 0);
        const h = Math.floor(safe / 60);
        const m = String(safe % 60).padStart(2, '0');
        return `${h}時間 ${m}分`;
    }

    function computeLiveWorkMinutes() {
        let mins = Number(latestSelf.workMinutes) || 0;
        const sessionBreak = Number(latestSelf.currentSessionBreakMinutes) || 0;
        if (latestSelf.status === 'WORKING' && latestSelf.clockInTime) {
            const start = new Date(latestSelf.clockInTime);
            if (!Number.isNaN(start.getTime())) {
                const elapsed = Math.max(0, Math.floor((Date.now() - start.getTime()) / 60000));
                mins += Math.max(0, elapsed - sessionBreak);
            }
        } else if (latestSelf.status === 'BREAKING' && latestSelf.clockInTime && latestSelf.breakStartTime) {
            const start = new Date(latestSelf.clockInTime);
            const brkStart = new Date(latestSelf.breakStartTime);
            if (!Number.isNaN(start.getTime()) && !Number.isNaN(brkStart.getTime())) {
                const workedUntilBreak = Math.max(0, Math.floor((brkStart.getTime() - start.getTime()) / 60000));
                mins += Math.max(0, workedUntilBreak - sessionBreak);
            }
        }
        return mins;
    }

    function computeLiveBreakMinutes() {
        let mins = Number(latestSelf.totalBreakMinutes) || 0;
        if (latestSelf.status === 'BREAKING' && latestSelf.breakStartTime) {
            const brkStart = new Date(latestSelf.breakStartTime);
            if (!Number.isNaN(brkStart.getTime())) {
                const elapsedBreak = Math.max(0, Math.floor((Date.now() - brkStart.getTime()) / 60000));
                mins += elapsedBreak;
            }
        }
        return mins;
    }

    function renderCounter() {
        if (showBreakMode) {
            modeLabelEl.textContent = '休憩時間';
            modeLabelEl.classList.add('is-break');
            counterEl.textContent = formatMinutes(computeLiveBreakMinutes());
        } else {
            modeLabelEl.textContent = '勤務時間';
            modeLabelEl.classList.remove('is-break');
            counterEl.textContent = formatMinutes(computeLiveWorkMinutes());
        }
    }

    function escapeHtml(str) {
        return String(str || '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function renderTeamModal(members) {
        if (!teamListEl) {
            return;
        }
        if (!Array.isArray(members) || members.length === 0) {
            teamListEl.innerHTML = '<li>同じチームのメンバーが見つかりません。</li>';
            return;
        }
        teamListEl.innerHTML = members.map(m => {
            const stLabel = STATUS_LABEL[m.status] || m.status;
            const safeName = escapeHtml(m.username);
            const safeStatus = escapeHtml(stLabel);
            return `<li><span>${safeName}</span><span class="rt-status-tag">${safeStatus}</span></li>`;
        }).join('');
    }

    async function fetchRealtime() {
        try {
            const res = await fetch('/api/attendance/realtime-status', { cache: 'no-store' });
            if (!res.ok) {
                return;
            }
            const data = await res.json();
            if (data.self) {
                const nextStatus = data.self.status || 'BEFORE_WORK';
                latestSelf = data.self;

                if (previousStatus !== nextStatus) {
                    showBreakMode = (nextStatus === 'BREAKING');
                    previousStatus = nextStatus;
                }
                renderCounter();
            }
            renderTeamModal(data.teamMembers);
        } catch (e) {
            // 通信エラー時は直前の表示を維持
        }
    }

    // 打刻操作のボタンが押されたら少し待って最新状態を取りに行く
    document.addEventListener('click', (e) => {
        const targetBtn = e.target.closest('button, a');
        if (!targetBtn || targetBtn.closest('#selfTimeWidget')) {
            return;
        }
        const txt = (targetBtn.textContent || '').trim();
        if (txt.includes('休憩') || txt.includes('出勤') || txt.includes('退勤')) {
            setTimeout(fetchRealtime, 500);
        }
    });

    if (toggleModeBtn) {
        toggleModeBtn.addEventListener('click', () => {
            showBreakMode = !showBreakMode;
            renderCounter();
        });
    }

    if (openTeamBtn) {
        openTeamBtn.addEventListener('click', () => {
            fetchRealtime();
            if (teamModal) {
                teamModal.style.display = 'flex';
            }
        });
    }

    if (closeTeamBtn) {
        closeTeamBtn.addEventListener('click', () => {
            if (teamModal) {
                teamModal.style.display = 'none';
            }
        });
    }

    if (teamModal) {
        teamModal.addEventListener('click', (e) => {
            if (e.target === teamModal) {
                teamModal.style.display = 'none';
            }
        });
    }

    fetchRealtime();
    setInterval(fetchRealtime, 5000);
    setInterval(renderCounter, 15000);
});