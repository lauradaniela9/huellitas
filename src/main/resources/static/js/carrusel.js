// Inicio: carrusel circular de mascotas destacadas.
// La tarjeta activa queda al centro; la anterior y la siguiente se asoman a los lados.
document.addEventListener('DOMContentLoaded', function () {
    var carrusel = document.querySelector('[data-carrusel]');
    if (!carrusel) return;

    var pista = carrusel.querySelector('[data-carrusel-pista]');
    if (!pista) return;

    var tarjetas = Array.prototype.slice.call(pista.querySelectorAll('.tarjeta-mascota'));
    var total = tarjetas.length;
    if (total === 0) return;

    var controles = carrusel.querySelector('[data-carrusel-controles]');
    var botonesPrev = carrusel.querySelectorAll('[data-carrusel-prev]');
    var botonesNext = carrusel.querySelectorAll('[data-carrusel-next]');
    var contenedorPuntos = carrusel.querySelector('[data-carrusel-puntos]');
    var botones = Array.prototype.slice.call(botonesPrev);
    botones = botones.concat(Array.prototype.slice.call(botonesNext));

    var INTERVALO = 5000;
    var indice = 0;
    var temporizador = null;
    var pausado = false;
    var reducido = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var inicioToque = null;

    function nombreDe(tarjeta) {
        var nombre = tarjeta.querySelector('.tm-nombre-carrusel span');
        return nombre ? nombre.textContent.trim() : 'esta mascota';
    }

    function clasePara(posicion) {
        var distancia = (posicion - indice + total) % total;
        if (distancia === 0) return 'activa';
        if (distancia === 1) return 'siguiente';
        if (distancia === total - 1) return 'anterior';
        return 'oculta';
    }

    function actualizarPuntos() {
        if (!contenedorPuntos) return;

        Array.prototype.forEach.call(contenedorPuntos.children, function (punto, posicion) {
            var activo = posicion === indice;
            punto.classList.toggle('activo', activo);
            if (activo) {
                punto.setAttribute('aria-current', 'true');
            } else {
                punto.removeAttribute('aria-current');
            }
            punto.setAttribute('aria-label', (activo ? 'Mascota actual: ' : 'Ir a ') + nombreDe(tarjetas[posicion]));
        });
    }

    function pintar() {
        tarjetas.forEach(function (tarjeta, posicion) {
            var clase = clasePara(posicion);
            var visible = clase !== 'oculta';

            tarjeta.classList.remove('activa', 'anterior', 'siguiente', 'oculta');
            tarjeta.classList.add(clase);
            tarjeta.setAttribute('aria-hidden', visible ? 'false' : 'true');

            // Las tarjetas ocultas no deben recibir foco ni clics.
            if ('inert' in tarjeta) tarjeta.inert = !visible;
        });

        actualizarPuntos();
    }

    function crearPuntos() {
        if (!contenedorPuntos) return;
        if (contenedorPuntos.children.length === total) return;

        contenedorPuntos.innerHTML = '';
        for (var i = 0; i < total; i++) {
            var punto = document.createElement('button');
            punto.type = 'button';
            punto.className = 'carrusel-punto';
            punto.dataset.indice = String(i);
            punto.setAttribute('aria-label', 'Ir a ' + nombreDe(tarjetas[i]));
            contenedorPuntos.appendChild(punto);
        }
    }

    function detenerAuto() {
        if (temporizador !== null) {
            window.clearInterval(temporizador);
            temporizador = null;
        }
    }

    function iniciarAuto() {
        detenerAuto();
        if (pausado || reducido || total <= 1) return;

        temporizador = window.setInterval(function () {
            indice = (indice + 1) % total;
            pintar();
        }, INTERVALO);
    }

    function irA(nuevo) {
        indice = ((nuevo % total) + total) % total;
        pintar();
        if (!pausado) iniciarAuto();
    }

    function irAnterior() {
        irA(indice - 1);
    }

    function irSiguiente() {
        irA(indice + 1);
    }

    botones.forEach(function (boton) {
        var esAnterior = boton.hasAttribute('data-carrusel-prev');
        boton.addEventListener('click', esAnterior ? irAnterior : irSiguiente);
    });

    if (contenedorPuntos) {
        contenedorPuntos.addEventListener('click', function (evento) {
            var punto = evento.target.closest('.carrusel-punto');
            if (punto) irA(Number(punto.dataset.indice));
        });
    }

    // Al tocar una tarjeta lateral, pasa al centro sin salir de la página.
    tarjetas.forEach(function (tarjeta, posicion) {
        tarjeta.addEventListener('click', function (evento) {
            if (evento.target.closest('a, button')) return;
            if (posicion !== indice) irA(posicion);
        });
    });

    // El avance automático se detiene mientras alguien lee o navega con el teclado.
    carrusel.addEventListener('mouseenter', function () {
        pausado = true;
        detenerAuto();
    });
    carrusel.addEventListener('mouseleave', function () {
        pausado = false;
        iniciarAuto();
    });
    carrusel.addEventListener('focusin', function () {
        pausado = true;
        detenerAuto();
    });
    carrusel.addEventListener('focusout', function (evento) {
        if (!carrusel.contains(evento.relatedTarget)) {
            pausado = false;
            iniciarAuto();
        }
    });

    carrusel.addEventListener('keydown', function (evento) {
        if (evento.key === 'ArrowLeft') {
            evento.preventDefault();
            irAnterior();
        } else if (evento.key === 'ArrowRight') {
            evento.preventDefault();
            irSiguiente();
        }
    });

    // Deslizar con el dedo en móvil.
    pista.addEventListener('touchstart', function (evento) {
        if (evento.touches.length !== 1) return;
        inicioToque = {
            x: evento.touches[0].clientX,
            y: evento.touches[0].clientY
        };
    }, { passive: true });

    pista.addEventListener('touchend', function (evento) {
        if (!inicioToque || evento.changedTouches.length === 0) return;

        var toque = evento.changedTouches[0];
        var dx = toque.clientX - inicioToque.x;
        var dy = toque.clientY - inicioToque.y;
        inicioToque = null;

        if (Math.abs(dx) > 45 && Math.abs(dx) > Math.abs(dy)) {
            if (dx < 0) {
                irSiguiente();
            } else {
                irAnterior();
            }
        }
    }, { passive: true });

    document.addEventListener('visibilitychange', function () {
        if (document.hidden) {
            detenerAuto();
        } else {
            iniciarAuto();
        }
    });

    var hayVarias = total > 1;
    if (controles) controles.hidden = !hayVarias;
    botones.forEach(function (boton) { boton.hidden = !hayVarias; });

    crearPuntos();
    pintar();
    iniciarAuto();
});
