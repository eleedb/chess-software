// De más a menos valiosa: es también el orden de la bandeja de capturas
const GLYPHS = { KING: '♚', QUEEN: '♛', ROOK: '♜', BISHOP: '♝', KNIGHT: '♞', PAWN: '♟︎' };
const NAMES = { k: 'KING', q: 'QUEEN', r: 'ROOK', b: 'BISHOP', n: 'KNIGHT', p: 'PAWN' };
const VALUES = { KING: 0, QUEEN: 9, ROOK: 5, BISHOP: 3, KNIGHT: 3, PAWN: 1 };
const ORDER = Object.keys(GLYPHS);

/** @param name KING, QUEEN... */
export const glyph = name => GLYPHS[name];
export const pieceName = letter => NAMES[letter.toLowerCase()];
export const totalValue = names => names.reduce((total, name) => total + VALUES[name], 0);
export const sortByValue = names => [...names].sort((a, b) => ORDER.indexOf(a) - ORDER.indexOf(b));
/** Clase CSS del color de una pieza. */
export const cssColor = color => color === 'WHITE' ? 'w' : 'b';
