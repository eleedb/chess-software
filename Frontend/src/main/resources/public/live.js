// The only JavaScript in the project. Java generates the HTML (GamePage); this only puts what arrives in its place.
const events = new EventSource('/game/events'); // open connection to the server

events.onmessage = event => {
    // Each message carries one or more HTML fragments with an id, for example <div id="banner">...</div>
    const message = document.createElement('template');
    message.innerHTML = event.data;
    for (const piece of message.content.children)
        document.getElementById(piece.id).outerHTML = piece.outerHTML; // the new one replaces the old one
};
