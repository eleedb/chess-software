import { FILES, colorOf } from '../application/Position.js';
import { $ } from './dom.js';
import { cssColor, glyph, pieceName } from './pieces.js';

/** Dibuja el tablero y avisa al caso de uso de la casilla pulsada. */
export class BoardView {
    #game;

    constructor(game) { this.#game = game; }

    render() {
        const ranks = [8, 7, 6, 5, 4, 3, 2, 1], files = [...FILES];
        if (this.#game.myColor === 'BLACK') { ranks.reverse(); files.reverse(); }
        $('board').replaceChildren(...ranks.flatMap(rank => files.map(file => {
            const cell = this.#cell(file, rank);
            if (rank === ranks[7]) cell.insertAdjacentHTML('beforeend', `<span class="coord f">${file}</span>`);
            if (file === files[0]) cell.insertAdjacentHTML('beforeend', `<span class="coord r">${rank}</span>`);
            return cell;
        })));
    }

    #cell(file, rank) {
        const { state, position, selected, legal } = this.#game;
        const square = file + rank, piece = position.pieceAt(square);
        const light = (FILES.indexOf(file) + rank) % 2 === 0;
        const inCheck = state.inCheck && !state.over && square === position.kingSquare(state.turn);

        const cell = document.createElement('div');
        cell.className = `sq ${light ? 'l' : 'd'}`;
        cell.dataset.square = square;
        cell.classList.toggle('last', square === state.lastMove?.from || square === state.lastMove?.to);
        cell.classList.toggle('sel', square === selected);
        cell.classList.toggle('check', inCheck);
        if (legal.includes(square)) cell.classList.add(piece ? 'cap' : 'dot');
        if (piece) cell.innerHTML = `<span class="piece ${cssColor(colorOf(piece))}">${glyph(pieceName(piece))}</span>`;
        cell.onclick = () => this.#game.selectSquare(square);
        return cell;
    }
}
