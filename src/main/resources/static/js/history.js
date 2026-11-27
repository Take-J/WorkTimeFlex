document.addEventListener('DOMContentLoaded', () => {
    const modal = document.getElementById('reqModal');
    const modalTitle = document.getElementById('reqModalTitle');
    const targetLabel = document.getElementById('reqTargetLabel');
    const openNewBtn = document.getElementById('openNewReqModalBtn');
    const cancelBtn = document.getElementById('cancelReqBtn');

    const workDateInput = document.getElementById('reqWorkDateInput');
    const clockInInput = document.getElementById('reqClockIn');
    const clockOutInput = document.getElementById('reqClockOut');
    const breakMinutesInput = document.getElementById('reqBreakMinutes');
    const statusSelect = document.getElementById('reqStatus');
    const reasonInput = document.getElementById('reqReason');

    function closeModal() {
        if (modal) {
            modal.style.display = 'none';
        }
    }

    openNewBtn?.addEventListener('click', () => {
        if (!modal) return;
        modalTitle.textContent = '未打刻日の勤怠修正申請';
        targetLabel.textContent = '打刻がない日の勤怠登録を管理者に依頼します。';
        workDateInput.readOnly = false;

        const ymVal = document.getElementById('yearMonth')?.value;
        workDateInput.value = ymVal ? (ymVal + '-01') : new Date().toISOString().slice(0, 10);
        clockInInput.value = '09:00';
        clockOutInput.value = '18:00';
        breakMinutesInput.value = '60';
        statusSelect.value = 'LEFT';
        reasonInput.value = '';

        modal.style.display = 'flex';
    });

    document.querySelectorAll('.req-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            if (!modal) return;
            const workDate = btn.dataset.workDate;
            const clockIn = btn.dataset.clockIn || '';
            const clockOut = btn.dataset.clockOut || '';
            const breakMinutes = btn.dataset.breakMinutes || '0';
            const status = btn.dataset.status || 'LEFT';

            modalTitle.textContent = '勤怠修正申請';
            targetLabel.textContent = '対象日: ' + workDate + ' の修正内容を申請します。';
            workDateInput.value = workDate;
            workDateInput.readOnly = true;
            clockInInput.value = clockIn;
            clockOutInput.value = clockOut;
            breakMinutesInput.value = breakMinutes;
            statusSelect.value = status;
            reasonInput.value = '';

            modal.style.display = 'flex';
        });
    });

    cancelBtn?.addEventListener('click', closeModal);

    modal?.addEventListener('click', (e) => {
        if (e.target === modal) {
            closeModal();
        }
    });

    document.querySelectorAll('form[method="post"]').forEach(form => {
        form.addEventListener('submit', () => {
            form.querySelectorAll('button[type="submit"]').forEach(btn => {
                btn.disabled = true;
            });
        });
    });
});
