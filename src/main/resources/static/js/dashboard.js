function updateButtonStates(status) {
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

function clockIn() {
    fetch('/api/attendance/clock-in', { method: 'POST' })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text); });
            }
            return response.json();
        })
        .then(data => {
            const nextStatus = data.status || 'WORKING';
            setMessage('出勤打刻が完了しました！', 'green');
            setStatusLabel(nextStatus);
            updateButtonStates(nextStatus);
        })
        .catch(error => {
            setMessage('エラー: ' + error.message, 'red');
        });
}

function clockOut() {
    fetch('/api/attendance/clock-out', { method: 'POST' })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text); });
            }
            return response.json();
        })
        .then(data => {
            const nextStatus = data.status || 'LEFT';
            setMessage('退勤打刻が完了しました！お疲れ様でした！', 'green');
            setStatusLabel(nextStatus);
            updateButtonStates(nextStatus);
        })
        .catch(error => {
            setMessage('エラー: ' + error.message, 'red');
        });
}

function breakIn() {
    fetch('/api/attendance/break-in', { method: 'POST' })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text); });
            }
            return response.json();
        })
        .then(data => {
            const nextStatus = data.status || 'BREAKING';
            setMessage('休憩を開始しました。', 'orange');
            setStatusLabel(nextStatus);
            updateButtonStates(nextStatus);
        })
        .catch(error => {
            setMessage('エラー: ' + error.message, 'red');
        });
}

function breakOut() {
    fetch('/api/attendance/break-out', { method: 'POST' })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text); });
            }
            return response.json();
        })
        .then(data => {
            const nextStatus = data.status || 'WORKING';
            setMessage('休憩を終了しました。お仕事再開です！', 'green');
            setStatusLabel(nextStatus);
            updateButtonStates(nextStatus);
        })
        .catch(error => {
            setMessage('エラー: ' + error.message, 'red');
        });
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