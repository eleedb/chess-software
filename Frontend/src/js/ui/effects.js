import { $ } from './dom.js';
import { cssColor, glyph } from './pieces.js';

// ---------- Sonido (Web Audio, sin ficheros) ----------
let audio = null;
// Los navegadores solo dejan sonar después de que el usuario pulse algo
document.addEventListener('click', () => { audio = new AudioContext(); }, { once: true });

export function playSound(frequency, ms, type = 'sine') {
    if (!audio) return;
    const oscillator = audio.createOscillator(), gain = audio.createGain(), end = audio.currentTime + ms / 1000;
    oscillator.type = type;
    oscillator.frequency.value = frequency;
    gain.gain.value = .06;
    gain.gain.exponentialRampToValueAtTime(.0001, end);
    oscillator.connect(gain);
    gain.connect(audio.destination);
    oscillator.start();
    oscillator.stop(end);
}

// ---------- Captura ----------
/** La pieza salta, gira y vuela a la bandeja de quien la comió; con anillo, partículas y temblor del tablero. */
export function animateCapture({ square, piece, color }, tray) {
    const cell = document.querySelector(`[data-square="${square}"]`).getBoundingClientRect();
    const x = cell.left + cell.width / 2, y = cell.top + cell.height / 2;

    playSound(160, 130, 'square');
    const shake = ['0,0', '-4px,2px', '4px,-2px', '-2px,0', '0,0'];
    $('board').animate(shake.map(offset => ({ transform: `translate(${offset})` })), { duration: 260 });

    launch('fx-ring', { left: x - 10, top: y - 10, width: 20, height: 20 }, [
        { transform: 'scale(.5)', opacity: 1 },
        { transform: `scale(${cell.width / 12})`, opacity: 0 }
    ], { duration: 500, easing: 'ease-out' });

    const colors = ['#ffd24a', '#ff9f43', '#ff6b6b', '#fff'];
    for (let i = 0; i < 14; i++) {
        const angle = Math.random() * Math.PI * 2, distance = cell.width * (.6 + Math.random() * .8);
        const dot = launch('fx-dot', { left: x - 4, top: y - 4 }, [
            { transform: 'translate(0,0) scale(1)', opacity: 1 },
            { transform: `translate(${Math.cos(angle) * distance}px,${Math.sin(angle) * distance}px) scale(.2)`, opacity: 0 }
        ], { duration: 450 + Math.random() * 300, easing: 'cubic-bezier(.1,.7,.3,1)' });
        dot.style.background = colors[i % colors.length];
    }

    const target = tray.getBoundingClientRect();
    const dx = target.left + 16 - x, dy = target.top + target.height / 2 - y;
    const box = { left: cell.left, top: cell.top, width: cell.width, height: cell.height };
    const ghost = launch(`fx-piece ${cssColor(color)}`, box, [
        { transform: 'translate(0,0) scale(1) rotate(0)', opacity: 1 },
        { offset: .3, transform: 'translate(0,-22px) scale(1.6) rotate(-14deg)', opacity: 1 },
        { transform: `translate(${dx}px,${dy}px) scale(.35) rotate(360deg)`, opacity: .2 }
    ], { duration: 950, easing: 'ease-in-out' });
    ghost.textContent = glyph(piece);
    ghost.style.fontSize = `${cell.width * .8}px`;
}

/** Crea un elemento encima de todo, lo anima y lo quita al terminar. */
function launch(className, box, keyframes, options) {
    const element = document.createElement('div');
    element.className = `fx ${className}`;
    for (const [property, pixels] of Object.entries(box)) element.style[property] = `${pixels}px`;
    document.body.appendChild(element);
    element.animate(keyframes, options).onfinish = () => element.remove();
    return element;
}
