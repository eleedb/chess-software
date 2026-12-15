// El único JavaScript del proyecto. El HTML lo genera Java (GamePage); aquí solo se coloca lo que va llegando.
const events = new EventSource('/game/events'); // conexión abierta con el servidor

events.onmessage = event => {
    // Cada mensaje trae uno o varios trozos de HTML con un id, por ejemplo <div id="banner">...</div>
    const message = document.createElement('template');
    message.innerHTML = event.data;
    for (const piece of message.content.children)
        document.getElementById(piece.id).outerHTML = piece.outerHTML; // el nuevo sustituye al antiguo
};
