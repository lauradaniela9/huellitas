// HU-05 / RF-07 (D-04, D-08): valida la foto y la reduce en el navegador
// a un máximo de 800 px de ancho (salida JPEG) antes de enviarla.
document.addEventListener('DOMContentLoaded', function () {
    var entrada = document.getElementById('foto');
    var aviso = document.getElementById('avisoFoto');
    var vista = document.getElementById('vistaPrevia');
    if (!entrada) return;

    var TIPOS = ['image/jpeg', 'image/png', 'image/webp'];
    var MAXIMO = 2 * 1024 * 1024;   // 2 MB
    var ANCHO_MAXIMO = 800;

    function mostrarError(texto) {
        aviso.textContent = texto;
        entrada.value = '';
        vista.classList.add('d-none');
    }

    function mostrarVista(url) {
        vista.src = url;
        vista.classList.remove('d-none');
    }

    entrada.addEventListener('change', function () {
        aviso.textContent = '';
        vista.classList.add('d-none');
        var archivo = entrada.files[0];
        if (!archivo) return;

        if (TIPOS.indexOf(archivo.type) === -1) {
            mostrarError('La foto debe ser JPG, PNG o WebP.');
            return;
        }
        if (archivo.size > MAXIMO) {
            mostrarError('La foto no puede pesar más de 2 MB.');
            return;
        }

        var imagen = new Image();
        var urlOriginal = URL.createObjectURL(archivo);
        imagen.onload = function () {
            if (imagen.width <= ANCHO_MAXIMO) {      // ya es pequeña: se deja igual
                mostrarVista(urlOriginal);
                return;
            }
            var alto = Math.round(imagen.height * ANCHO_MAXIMO / imagen.width);
            var lienzo = document.createElement('canvas');
            lienzo.width = ANCHO_MAXIMO;
            lienzo.height = alto;
            var ctx = lienzo.getContext('2d');
            ctx.fillStyle = '#ffffff';               // fondo blanco por si la imagen es PNG transparente
            ctx.fillRect(0, 0, ANCHO_MAXIMO, alto);
            ctx.drawImage(imagen, 0, 0, ANCHO_MAXIMO, alto);
            lienzo.toBlob(function (blob) {
                var nombre = archivo.name.replace(/\.[^.]+$/, '') + '.jpg';
                var nuevo = new File([blob], nombre, { type: 'image/jpeg' });
                var lista = new DataTransfer();
                lista.items.add(nuevo);
                entrada.files = lista.files;         // el formulario enviará la foto reducida
                mostrarVista(URL.createObjectURL(blob));
            }, 'image/jpeg', 0.85);
        };
        imagen.onerror = function () {
            mostrarError('No se pudo leer la imagen.');
        };
        imagen.src = urlOriginal;
    });
});
