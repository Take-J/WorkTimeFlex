document.addEventListener('DOMContentLoaded', () => {
    const modal = document.getElementById('editModal');
    const modalTitle = document.getElementById('modalTitle');
    const openAddBtn = document.getElementById('openAddModalBtn');
    const closeBtn = document.getElementById('closeEditModalBtn');

    const userSelectField = document.getElementById('modalUserSelectField');
    const userSelect = document.getElementById('modalTargetUserSelect');
    const workDateField = document.getElementById('modalWorkDateField');
    const workDateInput = document.getElementById('modalWorkDateInput');

    const targetUserIdHidden = document.getElementById('editTargetUserId');
    const workDateHidden = document.getElementById('editWorkDate');
    const targetLabel = document.getElementById('editTargetLabel');

    const clockInInput = document.getElementById('editClockIn');
    const clockOutInput = document.getElementById('editClockOut');
    const breakMinutesInput = document.getElementById('editBreakMinutes');
    const statusSelect = document.getElementById('editStatus');
    const noteInput = document.getElementById('editNote');

    function closeModal() {
        if (modal) {
            modal.style.display = 'none';
        }
    }

    openAddBtn?.addEventListener('click', () => {
        if (!modal) return;
        modalTitle.textContent = '勤怠データ手動追加';
        userSelectField.style.display = 'block';
        workDateField.style.display = 'block';

        const currentFilterUser = document.getElementById('userId')?.value;
        if (currentFilterUser) {
            userSelect.value = currentFilterUser;
        } else if (userSelect.options.length > 0) {
            userSelect.selectedIndex = 0;
        }

        const ymVal = document.getElementById('yearMonth')?.value;
        const defaultDate = ymVal ? (ymVal + '-01') : new Date().toISOString().slice(0, 10);
        workDateInput.value = defaultDate;

        targetUserIdHidden.value = userSelect.value;
        workDateHidden.value = workDateInput.value;
        targetLabel.textContent = '打刻がない日の勤怠を新規登録します（すでに同日データがある場合は上書き更新されます）。';

        clockInInput.value = '09:00';
        clockOutInput.value = '18:00';
        breakMinutesInput.value = '60';
        statusSelect.value = 'LEFT';
        noteInput.value = '';

        modal.style.display = 'flex';
    });

    userSelect?.addEventListener('change', () => {
        targetUserIdHidden.value = userSelect.value;
    });

    workDateInput?.addEventListener('change', () => {
        workDateHidden.value = workDateInput.value;
    });

    document.querySelectorAll('.edit-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            if (!modal) return;
            modalTitle.textContent = '勤怠データ修正';
            userSelectField.style.display = 'none';
            workDateField.style.display = 'none';

            const userId = btn.dataset.userId;
            const username = btn.dataset.username;
            const workDate = btn.dataset.workDate;
            const clockIn = btn.dataset.clockIn || '';
            const clockOut = btn.dataset.clockOut || '';
            const breakMinutes = btn.dataset.breakMinutes || '0';
            const status = btn.dataset.status || 'LEFT';

            targetUserIdHidden.value = userId;
            workDateHidden.value = workDate;
            targetLabel.textContent = (username ? username + '（ID: ' + userId + '）' : 'ユーザーID: ' + userId)
                + ' / 対象日: ' + workDate;
            clockInInput.value = clockIn;
            clockOutInput.value = clockOut;
            breakMinutesInput.value = breakMinutes;
            statusSelect.value = status;
            noteInput.value = '';

            modal.style.display = 'flex';
        });
    });

    closeBtn?.addEventListener('click', closeModal);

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
