export const $ = id => document.getElementById(id);

export const COLOR_NAMES = { WHITE: 'Blancas', BLACK: 'Negras' };

const ENTITIES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
export const escapeHtml = text => String(text).replace(/[&<>"']/g, c => ENTITIES[c]);

export function showScreen(id) {
    for (const screen of document.querySelectorAll('.screen')) screen.style.display = 'none';
    $(id).style.display = id === 'game' ? 'flex' : 'block';
}

export function showMessage(id, text = '', ok = false) {
    $(id).textContent = text;
    $(id).className = ok ? 'msg ok' : 'msg';
}
