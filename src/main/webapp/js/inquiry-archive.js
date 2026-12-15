(() => {
    'use strict';
    const message = document.getElementById('archive-message');
    const board = message.closest('.board-container');
    const start = document.getElementById('archive-start');
    const cancel = document.getElementById('archive-cancel');
    const submit = document.getElementById('archive-submit');
    const pageCheck = document.getElementById('archive-page');
    const checks = Array.from(board.querySelectorAll('tbody .archive-check'));
    const limit = Number(message.dataset.limit);
    const filters = new URLSearchParams(location.search);
    const key = 'archive-draft:' + message.dataset.url;
    // 페이지 번호·표시 개수만 달라질 때는 유지한다. 다른 로그인이나 필터에는 넘기지 않는다.
    const scope = JSON.stringify([message.dataset.token, filters.get('type'), filters.get('company')]);
    let draft;
    try { draft = JSON.parse(sessionStorage.getItem(key)); } catch (_) { /* 새 선택으로 시작 */ }
    let editing = draft?.scope === scope && Array.isArray(draft.ids);
    let busy = false;
    const ids = new Set(editing ? draft.ids : []);
    const hint = '삭제할 신청을 선택하세요. 다른 페이지로 이동해도 선택은 유지됩니다.';

    function render() {
        board.classList.toggle('archive-mode', editing);
        start.hidden = editing;
        cancel.hidden = submit.hidden = !editing;
        cancel.disabled = busy;
        submit.disabled = busy || !ids.size;
        submit.textContent = '선택한 ' + ids.size + '건 삭제';
        let checked = 0;
        for (const check of checks) {
            check.disabled = busy;
            check.checked = editing && ids.has(check.value);
            check.closest('tr').classList.toggle('is-selected', check.checked);
            if (check.checked) checked++;
        }
        pageCheck.disabled = busy || !checks.length;
        pageCheck.checked = checked > 0 && checked === checks.length;
        pageCheck.indeterminate = checked > 0 && checked < checks.length;
    }

    function save() {
        try {
            if (editing) sessionStorage.setItem(key, JSON.stringify({scope, ids: Array.from(ids)}));
            else sessionStorage.removeItem(key);
        } catch (_) {
            message.textContent = '이 탭에서 선택을 기억할 수 없습니다. 브라우저의 세션 저장소를 허용해 주세요.';
            editing = false;
            ids.clear();
        }
        render();
    }

    function choose(items, selected) {
        if (busy || !editing) return;
        if (selected && ids.size + items.filter(item => !ids.has(item.value)).length > limit) {
            message.textContent = '한 번에 최대 ' + limit + '건까지 선택할 수 있습니다.';
            render();
            return;
        }
        for (const item of items) {
            if (selected) ids.add(item.value);
            else ids.delete(item.value);
        }
        message.textContent = hint;
        save();
    }

    start.addEventListener('click', () => { editing = true; message.textContent = hint; save(); });
    cancel.addEventListener('click', () => { editing = false; ids.clear(); message.textContent = ''; save(); });
    for (const check of checks) {
        check.addEventListener('change', () => choose([check], check.checked));
        check.closest('tr').addEventListener('click', event => {
            if (!editing || event.target === check) return;
            event.preventDefault(); // 삭제 모드에서는 제목을 눌러도 상세 화면 대신 행을 선택한다.
            choose([check], !ids.has(check.value));
        });
    }
    pageCheck.addEventListener('change', () => choose(checks, pageCheck.checked));
    submit.addEventListener('click', async () => {
        if (busy || !editing || !ids.size) return;
        if (!window.confirm('다른 페이지의 선택을 포함해 총 ' + ids.size + '건을 삭제 이력에 기록할까요? 원본은 보존되며 게시판에서는 숨겨집니다.')) return;
        busy = true;
        render();
        try {
            const response = await fetch(message.dataset.url, {
                method: 'POST', credentials: 'same-origin', headers: {'X-CSRF-Token': message.dataset.token},
                body: new URLSearchParams({ids: Array.from(ids).join(',')})
            });
            if (response.status === 204) {
                sessionStorage.setItem(key, JSON.stringify({scope, archived: ids.size}));
                location.reload();
                return;
            }
            if (response.status === 409) {
                message.textContent = '이미 처리됐거나 삭제할 수 없는 신청이 있어 아무 건도 처리하지 않았습니다. 취소한 뒤 새로고침해 주세요.';
            } else if (response.status === 401 || response.status === 403) {
                message.textContent = '로그인 상태 또는 삭제 권한을 확인해 주세요.';
            } else {
                message.textContent = '삭제 이력을 기록하지 못했습니다. 새로고침 후 확인해 주세요.';
            }
        } catch (_) {
            message.textContent = '처리 결과를 확인하지 못했습니다. 새로고침 후 목록을 확인해 주세요.';
        }
        busy = false;
        render();
    });

    if (editing) message.textContent = hint;
    else if (draft?.scope === scope && draft.archived) message.textContent = draft.archived + '건을 삭제 이력에 기록했습니다.';
    save();
    window.addEventListener('pageshow', event => { if (event.persisted) location.reload(); });
})();
