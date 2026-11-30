let currentStatus = 'BEFORE_WORK';
let isSubmitting = false;

function getCsrfHeaders() {
    const token = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const headerName = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';
    if (!token) {
        return {};
    }
    return { [headerName]: token };
}

function disableAllStampButtons() {
    ['btnClockIn', 'btnBreakIn', 'btnBreakOut', 'btnClockOut'].forEach(id => {
        const btn = document.getElementById(id);
        if (btn) btn.disabled = true;
    });
}

function updateButtonStates(status) {
    currentStatus = status || 'BEFORE_WORK';
    const btnIn = document.getElementById('btnClockIn');
    const btnBreakIn = document.getElementById('btnBreakIn');
    const btnBreakOut = document.getElementById('btnBreakOut');
    const btnOut = document.getElementById('btnClockOut');

    const buttons = [btnIn, btnBreakIn, btnBreakOut, btnOut];
    buttons.forEach(btn => {
        if (!btn) return;
        btn.disabled = true;
    });

    let activeButtons = [];
    if (status === 'BEFORE_WORK' || !status) {
        activeButtons = [btnIn];
    } else if (status === 'WORKING') {
        activeButtons = [btnBreakIn, btnOut];
    } else if (status === 'BREAKING') {
        activeButtons = [btnBreakOut];
    } else if (status === 'LEFT') {
        activeButtons = [btnIn];
    }

    activeButtons.forEach(btn => {
        if (!btn) return;
        btn.disabled = false;
    });
}

function setMessage(text, color) {
    const msgEl = document.getElementById('message');
    if (!msgEl) return;
    msgEl.style.color = color;
    msgEl.innerText = text;
}

function setStatusLabel(status) {
    const statusEl = document.getElementById('statusText');
    if (!statusEl) return;
    const statusTextMap = {
        'BEFORE_WORK': '未出勤',
        'WORKING': '出勤中 (WORKING)',
        'BREAKING': '休憩中 (BREAKING)',
        'LEFT': '退勤済み (LEFT)'
    };
    statusEl.innerText = statusTextMap[status] || '未出勤';
}

function postStamp(url, defaultNextStatus, successMsg, successColor) {
    if (isSubmitting) return;
    isSubmitting = true;
    disableAllStampButtons();

    fetch(url, {
        method: 'POST',
        headers: getCsrfHeaders()
    })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text || '打刻処理に失敗しました'); });
            }
            return response.json();
        })
        .then(data => {
            const nextStatus = data.status || defaultNextStatus;
            setMessage(successMsg, successColor);
            setStatusLabel(nextStatus);
            updateButtonStates(nextStatus);
        })
        .catch(error => {
            setMessage('エラー: ' + error.message, 'red');
            updateButtonStates(currentStatus);
        })
        .finally(() => {
            isSubmitting = false;
        });
}

function clockIn() {
    postStamp('/api/attendance/clock-in', 'WORKING', '出勤打刻が完了しました！', 'green');
}

function clockOut() {
    postStamp('/api/attendance/clock-out', 'LEFT', '退勤打刻が完了しました！お疲れ様でした！', 'green');
}

function breakIn() {
    postStamp('/api/attendance/break-in', 'BREAKING', '休憩を開始しました。', 'orange');
}

function breakOut() {
    postStamp('/api/attendance/break-out', 'WORKING', '休憩を終了しました。お仕事再開です！', 'green');
}

document.addEventListener('DOMContentLoaded', () => {
    document.getElementById('btnClockIn')?.addEventListener('click', clockIn);
    document.getElementById('btnBreakIn')?.addEventListener('click', breakIn);
    document.getElementById('btnBreakOut')?.addEventListener('click', breakOut);
    document.getElementById('btnClockOut')?.addEventListener('click', clockOut);

    fetch('/api/attendance/status')
        .then(response => {
            if (!response.ok) {
                throw new Error('ステータスの取得に失敗しました');
            }
            return response.json();
        })
        .then(data => {
            const status = data.status || 'BEFORE_WORK';
            setStatusLabel(status);
            updateButtonStates(status);
        })
        .catch(error => {
            console.error('初期状態の取得エラー:', error);
            setStatusLabel('BEFORE_WORK');
            updateButtonStates('BEFORE_WORK');
        });
});
