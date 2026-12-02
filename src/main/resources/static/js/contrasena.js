// Ojito para ver u ocultar la contraseña (pantalla de inicio de sesión)
document.querySelectorAll('[data-ver]').forEach(function (boton) {
    boton.addEventListener('click', function () {
        var campo = document.getElementById(boton.dataset.ver);
        var icono = boton.querySelector('i');
        var mostrar = campo.type === 'password';
        campo.type = mostrar ? 'text' : 'password';
        icono.className = mostrar ? 'fa-regular fa-eye-slash' : 'fa-regular fa-eye';
    });
});
