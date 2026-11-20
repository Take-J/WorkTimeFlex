// ステータスに応じてボタンの活性/非活性および見た目を制御する関数
function updateButtonStates(status) {
    const btnIn = document.getElementById('btnClockIn');
    const btnBreakIn = document.getElementById('btnBreakIn');
    const btnBreakOut = document.getElementById('btnBreakOut');
    const btnOut = document.getElementById('btnClockOut');

    // すべて一旦無効化＆見た目を薄くする
    const buttons = [btnIn, btnBreakIn, btnBreakOut, btnOut];
    buttons.forEach(btn => {
        btn.disabled = true;
        btn.style.opacity = "0.4";
        btn.style.cursor = "not-allowed";
    });

	// ステータスに応じて「押せるボタン」だけ有効化＆色を戻す
	    let activeButtons = [];
	    if (status === 'BEFORE_WORK' || !status) {
	        activeButtons = [btnIn];
	    } else if (status === 'WORKING') {
	        activeButtons = [btnBreakIn, btnOut];
	    } else if (status === 'BREAKING') {
	        activeButtons = [btnBreakOut];
	    } else if (status === 'LEFT') {
	        activeButtons = [btnIn]; // 退勤済みでも「出勤」を活性化（再出勤・フレックス対応）
	    }

    activeButtons.forEach(btn => {
        btn.disabled = false;
        btn.style.opacity = "1.0";
        btn.style.cursor = "pointer";
    });
}

// ページ読み込み時に現在のステータスを自動取得して初期化
document.addEventListener('DOMContentLoaded', () => {
    fetch('/api/attendance/status')
        .then(response => {
            if (!response.ok) {
                throw new Error('ステータスの取得に失敗しました');
            }
            return response.json();
        })
        .then(data => {
            const status = data.status || 'BEFORE_WORK';
            
            const statusTextMap = {
                'BEFORE_WORK': '未出勤',
                'WORKING': '出勤中 (WORKING)',
                'BREAKING': '休憩中 (BREAKING)',
                'LEFT': '退勤済み (LEFT)'
            };
            
            document.getElementById('statusText').innerText = statusTextMap[status] || '未出勤';
            updateButtonStates(status);
        })
        .catch(error => {
            console.error('初期状態の取得エラー:', error);
            updateButtonStates('BEFORE_WORK');
        });
});

// 非同期（Fetch API）での出勤処理
function clockIn() {
    fetch('/api/attendance/clock-in', { method: 'POST' })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text); });
            }
            return response.json();
        })
        .then(data => {
            document.getElementById('message').style.color = 'green';
            document.getElementById('message').innerText = '出勤打刻が完了しました！';
            document.getElementById('statusText').innerText = '出勤中 (WORKING)';
            updateButtonStates(data.status || 'WORKING');
        })
        .catch(error => {
            document.getElementById('message').style.color = 'red';
            document.getElementById('message').innerText = 'エラー: ' + error.message;
        });
}

// 非同期（Fetch API）での退勤処理
function clockOut() {
    fetch('/api/attendance/clock-out', { method: 'POST' })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text); });
            }
            return response.json();
        })
        .then(data => {
            document.getElementById('message').style.color = 'green';
            document.getElementById('message').innerText = '退勤打刻が完了しました！お疲れ様でした！';
            document.getElementById('statusText').innerText = '退勤済み (LEFT)';
            updateButtonStates(data.status || 'LEFT');
        })
        .catch(error => {
            document.getElementById('message').style.color = 'red';
            document.getElementById('message').innerText = 'エラー: ' + error.message;
        });
}

// 休憩開始
function breakIn() {
    fetch('/api/attendance/break-in', { method: 'POST' })
        .then(response => {
            if (!response.ok) return response.text().then(text => { throw new Error(text); });
            return response.json();
        })
        .then(data => {
            document.getElementById('message').style.color = 'orange';
            document.getElementById('message').innerText = '休憩を開始しました。';
            document.getElementById('statusText').innerText = '休憩中 (BREAKING)';
            updateButtonStates(data.status || 'BREAKING');
        })
        .catch(error => {
            document.getElementById('message').style.color = 'red';
            document.getElementById('message').innerText = 'エラー: ' + error.message;
        });
}

// 休憩終了
function breakOut() {
    fetch('/api/attendance/break-out', { method: 'POST' })
        .then(response => {
            if (!response.ok) return response.text().then(text => { throw new Error(text); });
            return response.json();
        })
        .then(data => {
            document.getElementById('message').style.color = 'green';
            document.getElementById('message').innerText = '休憩を終了しました。お仕事再開です！';
            document.getElementById('statusText').innerText = '出勤中 (WORKING)';
            updateButtonStates(data.status || 'WORKING');
        })
        .catch(error => {
            document.getElementById('message').style.color = 'red';
            document.getElementById('message').innerText = 'エラー: ' + error.message;
        });
}