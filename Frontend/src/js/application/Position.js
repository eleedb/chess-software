export const FILES = 'abcdefgh';

/** Piezas del tablero a partir de un FEN. Las casillas se nombran "e4"; las piezas blancas van en mayúscula. */
export class Position {
    #rows;

    constructor(fen) {
        this.#rows = fen.split(' ')[0].split('/').map(row => row.replace(/\d/g, n => ' '.repeat(n)));
    }

    /** Letra de la pieza, o null si la casilla está vacía. */
    pieceAt(square) {
        const piece = this.#rows[8 - square[1]][FILES.indexOf(square[0])];
        return piece === ' ' ? null : piece;
    }

    kingSquare(color) {
        const king = color === 'WHITE' ? 'K' : 'k';
        const row = this.#rows.findIndex(r => r.includes(king));
        return row < 0 ? null : FILES[this.#rows[row].indexOf(king)] + (8 - row);
    }
}

export const colorOf = piece => piece === piece.toUpperCase() ? 'WHITE' : 'BLACK';
