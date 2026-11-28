/* Configuración central de conexión con el backend */
const CONFIG = {
  // Cambia a true para probar en local y a false para Render
  USAR_LOCAL: false,

  URL_LOCAL: "http://localhost:8080/mavenproject3/resources",
  URL_PRODUCCION: "https://empresatransporte.onrender.com/mavenproject3/resources",

  get API_BASE() {
    return this.USAR_LOCAL ? this.URL_LOCAL : this.URL_PRODUCCION;
  }
};

/* Control global de tema claro/oscuro y toggle de contraseña */
(function () {
  const KEY = "transporte_hn_tema";
  const inicial = localStorage.getItem(KEY) || "dark";
  document.documentElement.setAttribute("data-theme", inicial);

  document.addEventListener("DOMContentLoaded", function () {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "btn sm";
    btn.id = "btnTema";

    const actualizarTexto = function () {
      const oscuro = document.documentElement.getAttribute("data-theme") === "dark";
      btn.textContent = oscuro ? "Modo claro" : "Modo oscuro";
    };

    actualizarTexto();

    btn.addEventListener("click", function () {
      const actual = document.documentElement.getAttribute("data-theme");
      const nuevo = actual === "dark" ? "light" : "dark";
      document.documentElement.setAttribute("data-theme", nuevo);
      localStorage.setItem(KEY, nuevo);
      actualizarTexto();
    });

    const userMenu = document.querySelector(".user-menu");
    if (userMenu) {
      userMenu.insertBefore(btn, userMenu.firstChild);
    } else if (document.getElementById("formLogin")) {
      document.body.appendChild(btn);
    }

    const inputClave = document.getElementById("clave");
    const btnClave = document.getElementById("btnToggleClave");
    if (inputClave && btnClave) {
      btnClave.addEventListener("click", function () {
        const esPassword = inputClave.type === "password";
        inputClave.type = esPassword ? "text" : "password";
        btnClave.textContent = esPassword ? "Ocultar" : "Mostrar";
      });
    }
  });
})();