/* Transporte HN - Lógica multipágina conectada a API REST */
(function () {
  'use strict';

  var API = (typeof CONFIG !== 'undefined' && CONFIG.API_BASE)
    ? CONFIG.API_BASE
    : 'https://empresatransporte.onrender.com/mavenproject3/resources';

  var paginaActual = (window.location.pathname.split('/').pop() || 'index.html').toLowerCase();
  var esPaginaPublica = paginaActual === '' ||
    paginaActual === 'index.html' ||
    paginaActual === 'login.html' ||
    paginaActual === 'error.html';

  function escaparHtml(valor) {
    return String(valor == null ? '' : valor)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function mostrarFlash(mensaje, tipo) {
    if (!tipo) tipo = 'ok';
    var cont = document.getElementById('flashContainer');
    if (!cont) return;
    cont.innerHTML = '<div class="flash ' + tipo + '"><span>' + escaparHtml(mensaje) + '</span></div>';
  }

  function obtenerSesion() {
    try {
      return JSON.parse(sessionStorage.getItem('transporte_sesion') || 'null');
    } catch (_) {
      return null;
    }
  }

  function guardarSesion(data) {
    sessionStorage.setItem('transporte_sesion', JSON.stringify(data));
  }

  function limpiarSesion() {
    sessionStorage.removeItem('transporte_sesion');
  }

  function headersApi() {
    var h = { 'Content-Type': 'application/json' };
    var sesion = obtenerSesion();
    if (sesion && sesion.token) {
      h['Authorization'] = 'Bearer ' + sesion.token;
    }
    return h;
  }

  async function apiFetch(ruta, opciones) {
    opciones = opciones || {};
    var resp = await fetch(API + ruta, Object.assign({
      headers: headersApi()
    }, opciones));

    if (!resp.ok) {
      var detalle = 'Error HTTP ' + resp.status;
      try {
        var errJson = await resp.json();
        detalle = errJson.mensaje || errJson.error || detalle;
      } catch (_) {}
      throw new Error(detalle);
    }

    var texto = await resp.text();
    return texto ? JSON.parse(texto) : null;
  }

  function formToJson(form) {
    var obj = {};
    new FormData(form).forEach(function (val, key) {
      obj[key] = typeof val === 'string' ? val.trim() : val;
    });
    return obj;
  }

  // ---- Sesión y cabecera ----
  var sesion = obtenerSesion();
  if (!esPaginaPublica && !sesion) {
    window.location.replace('login.html');
    return;
  }

  var spanUsuario = document.getElementById('usuarioActual');
  if (spanUsuario && sesion) {
    var partesNombre = [sesion.nombre, sesion.apellido].filter(Boolean);
    var nombreMostrar = partesNombre.length ? partesNombre.join(' ') : (sesion.usuario || 'Empleado');
    spanUsuario.textContent = sesion.cargo ? (sesion.cargo + ': ' + nombreMostrar) : nombreMostrar;
  }

  var btnLogout = document.getElementById('btnLogout');
  if (btnLogout) {
    btnLogout.addEventListener('click', function (e) {
      e.preventDefault();
      limpiarSesion();
      window.location.href = 'login.html';
    });
  }

  // ---- Buscador de tablas: <input data-filtro="#idTabla"> ----
  document.querySelectorAll('input[data-filtro]').forEach(function (inp) {
    inp.addEventListener('input', function () {
      var q = inp.value.toLowerCase();
      document.querySelectorAll(inp.dataset.filtro + ' tbody tr').forEach(function (tr) {
        tr.style.display = tr.textContent.toLowerCase().indexOf(q) > -1 ? '' : 'none';
      });
    });
  });

  // ---- Confirmaciones: <form data-confirmar="mensaje"> ----
  document.querySelectorAll('form[data-confirmar]').forEach(function (f) {
    f.addEventListener('submit', function (e) {
      if (!confirm(f.dataset.confirmar)) e.preventDefault();
    });
  });

  // ---- Login ----
  var btnToggleClave = document.getElementById('btnToggleClave');
  var inputClave = document.getElementById('clave');
  if (btnToggleClave && inputClave) {
    btnToggleClave.addEventListener('click', function () {
      var esOculta = inputClave.type === 'password';
      inputClave.type = esOculta ? 'text' : 'password';
      btnToggleClave.textContent = esOculta ? 'Ocultar' : 'Mostrar';
    });
  }

  var formLogin = document.getElementById('formLogin');
  if (formLogin) {
    formLogin.addEventListener('submit', async function (e) {
      e.preventDefault();
      var errBox = document.getElementById('loginError');
      var btnSubmit = formLogin.querySelector('button[type="submit"]');
      if (errBox) errBox.style.display = 'none';
      if (btnSubmit) btnSubmit.disabled = true;

      var payload = {
        usuario: formLogin.usuario.value.trim(),
        clave: formLogin.clave.value
      };

      try {
        var res = await apiFetch('/login', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        guardarSesion(res || { usuario: payload.usuario });
        window.location.href = 'dashboard.html';
      } catch (err) {
        if (errBox) {
          errBox.textContent = err.message || 'Credenciales inválidas.';
          errBox.style.display = 'flex';
        }
        if (btnSubmit) btnSubmit.disabled = false;
      }
    });
  }

  // ---- Buses ----
  var tbodyBuses = document.getElementById('tbodyBuses');
  async function cargarBuses() {
    if (!tbodyBuses) return;
    try {
      var lista = await apiFetch('/buses');
      if (!Array.isArray(lista) || !lista.length) {
        tbodyBuses.innerHTML = '<tr><td colspan="6" class="empty">Sin buses.</td></tr>';
        return;
      }
      tbodyBuses.innerHTML = lista.map(function (b) {
        var unidad = [b.marca, b.modelo, b.anio].filter(Boolean).join(' ');
        var tipo = b.tipoBus || b.tipo || '';
        var estado = b.estado || 'Disponible';
        return '<tr>' +
          '<td class="mono">' + escaparHtml(b.placa || '') + '</td>' +
          '<td>' + escaparHtml(unidad) + '</td>' +
          '<td class="num">' + escaparHtml(b.capacidad != null ? b.capacidad : '') + '</td>' +
          '<td>' + escaparHtml(tipo) + '</td>' +
          '<td><span class="badge b-green">' + escaparHtml(estado) + '</span></td>' +
          '<td></td>' +
        '</tr>';
      }).join('');
    } catch (err) {
      mostrarFlash('No se pudieron cargar los buses: ' + err.message, 'error');
    }
  }

  var formBus = document.getElementById('formBus');
  if (formBus) {
    formBus.addEventListener('submit', async function (e) {
      e.preventDefault();
      var raw = formToJson(formBus);
      var payload = {
        placa: raw.placa || '',
        capacidad: raw.capacidad !== '' && raw.capacidad != null ? Number(raw.capacidad) : 0,
        marca: raw.marca || '',
        modelo: raw.modelo || '',
        anio: raw.anio !== '' && raw.anio != null ? Number(raw.anio) : null,
        tipoBus: raw.tipoBus || '',
        estado: 'Disponible'
      };
      if (raw.fechaAdquisicion) {
        payload.fechaAdquisicion = raw.fechaAdquisicion;
      }
      try {
        await apiFetch('/buses', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formBus.reset();
        mostrarFlash('Bus guardado correctamente.');
        cargarBuses();
      } catch (err) {
        mostrarFlash('Error al guardar bus: ' + err.message, 'error');
      }
    });
  }

  // ---- Dashboard ----
  var tbodySalidas = document.getElementById('tbodySalidas');
  var chartSemana = document.getElementById('chartSemana');

  function renderIndicadores(ind) {
    ind = ind || {};
    var elBoletos = document.getElementById('statBoletosHoy');
    var elVentas = document.getElementById('statVentasHoy');
    var elRuta = document.getElementById('statBusesEnRuta');
    var elMant = document.getElementById('statEnMantenimiento');

    if (elBoletos) elBoletos.textContent = ind.boletoshoy != null ? ind.boletoshoy : 0;
    if (elVentas) {
      var monto = Number(ind.ventashoy || 0);
      elVentas.textContent = 'L ' + monto.toLocaleString('es-HN', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
    }
    if (elRuta) elRuta.textContent = ind.busesenruta != null ? ind.busesenruta : 0;
    if (elMant) elMant.textContent = ind.enmantenimiento != null ? ind.enmantenimiento : 0;
  }

  function renderSalidas(salidas) {
    if (!tbodySalidas) return;
    if (!Array.isArray(salidas) || !salidas.length) {
      tbodySalidas.innerHTML = '<tr><td colspan="5" class="empty">No hay salidas programadas.</td></tr>';
      return;
    }
    tbodySalidas.innerHTML = salidas.map(function (s) {
      var horaTxt = [s.fecha, s.hora].filter(Boolean).join(' ');
      return '<tr>' +
        '<td>' + escaparHtml(s.ruta || '') + '</td>' +
        '<td>' + escaparHtml(horaTxt) + '</td>' +
        '<td class="mono">' + escaparHtml(s.bus || '') + '</td>' +
        '<td class="num">' + escaparHtml(s.libres != null ? s.libres : 0) + '</td>' +
        '<td><span class="badge b-green">' + escaparHtml(s.estado || '') + '</span></td>' +
        '</tr>';
    }).join('');
  }

  function renderSemana(semana) {
    if (!chartSemana) return;
    if (!Array.isArray(semana) || !semana.length) {
      chartSemana.innerHTML = '<div class="empty">Sin datos de ventas.</div>';
      return;
    }
    var maxVal = semana.reduce(function (acc, item) {
      var val = Number(item.total || 0);
      return val > acc ? val : acc;
    }, 0);

    chartSemana.innerHTML = semana.map(function (d, idx) {
      var total = Number(d.total || 0);
      var pct = maxVal > 0 ? Math.max(4, Math.round((total / maxVal) * 100)) : 4;
      var esHoy = d.hoy === true || idx === semana.length - 1;
      return '<div class="bar' + (esHoy ? ' hoy' : '') + '" title="L ' + total.toFixed(2) + '">' +
        '<em>L ' + total.toFixed(0) + '</em>' +
        '<b style="height:' + pct + '%"></b>' +
        '<span>' + escaparHtml(d.dia || '') + '</span>' +
        '</div>';
    }).join('');
  }

  async function cargarDashboard() {
    if (!tbodySalidas && !chartSemana && !document.getElementById('statBoletosHoy')) return;
    try {
      var data = await apiFetch('/dashboard');
      if (!data) return;
      renderIndicadores(data.indicadores);
      renderSalidas(data.salidas);
      renderSemana(data.semana);
    } catch (err) {
      mostrarFlash('No se pudo cargar el panel: ' + err.message, 'error');
    }
  }

  // ---- Módulos operativos ----
  function badgeModulo(estado) {
    var est = String(estado || '').toLowerCase();
    if (est === 'disponible' || est === 'pagado' || est === 'activo' || est === 'programado') {
      return '<span class="badge b-green">' + escaparHtml(estado || '') + '</span>';
    }
    if (est === 'reembolsado' || est === 'anulado' || est === 'en mantenimiento' || est === 'inactivo') {
      return '<span class="badge b-amber">' + escaparHtml(estado || '') + '</span>';
    }
    return '<span class="badge">' + escaparHtml(estado || '') + '</span>';
  }

  function renderHorarios(lista) {
    var tb = document.getElementById('tbodyHorarios');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty">Sin horarios.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (h) {
      var ocup = h.ocupados != null ? h.ocupados : 0;
      var cap = h.capacidad != null ? h.capacidad : 0;
      var salidaTxt = [h.fechaSalida || h.fecha, h.horaSalida || h.hora].filter(Boolean).join(' ') || (h.salida || '');
      return '<tr>' +
        '<td>' + escaparHtml(h.ruta || '') + '</td>' +
        '<td class="mono">' + escaparHtml(h.bus || '') + '</td>' +
        '<td>' + escaparHtml(h.conductor || '') + '</td>' +
        '<td>' + escaparHtml(salidaTxt) + '</td>' +
        '<td class="num">' + escaparHtml(ocup + ' / ' + cap) + '</td>' +
        '<td>' + badgeModulo(h.estado) + '</td>' +
        '<td></td>' +
        '</tr>';
    }).join('');
  }

  function renderRutas(lista) {
    var tb = document.getElementById('tbodyRutas');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty">Sin rutas.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (r) {
      var tramo = r.tramo || [r.origen, r.destino].filter(Boolean).join(' → ');
      var kmVal = r.km != null ? r.km : r.distanciaKm;
      var kmTxt = kmVal != null && kmVal !== '' ? (Number(kmVal).toFixed(2) + ' km') : '';
      return '<tr>' +
        '<td>' + escaparHtml(r.nombre || r.nombreRuta || '') + '</td>' +
        '<td>' + escaparHtml(tramo) + '</td>' +
        '<td class="num">' + escaparHtml(kmTxt) + '</td>' +
        '<td>' + escaparHtml(r.duracion || r.duracionEstimada || '') + '</td>' +
        '<td>' + badgeModulo(r.estado) + '</td>' +
        '<td></td>' +
        '</tr>';
    }).join('');
  }

  function renderTerminales(lista) {
    var tb = document.getElementById('tbodyTerminales');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="4" class="empty">Sin terminales.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (t) {
      return '<tr>' +
        '<td>' + escaparHtml(t.nombre || '') + '</td>' +
        '<td>' + escaparHtml(t.ciudad || '') + '</td>' +
        '<td>' + escaparHtml(t.telefono || '') + '</td>' +
        '<td>' + badgeModulo(t.estado) + '</td>' +
        '</tr>';
    }).join('');
  }

  function renderClientes(lista) {
    var tb = document.getElementById('tbodyClientes');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="5" class="empty">Sin clientes.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (c) {
      var nom = [c.nombre, c.apellido].filter(Boolean).join(' ');
      return '<tr>' +
        '<td>' + escaparHtml(nom) + '</td>' +
        '<td class="mono">' + escaparHtml(c.identidad || '') + '</td>' +
        '<td>' + escaparHtml(c.telefono || '') + '</td>' +
        '<td>' + badgeModulo(c.estado || 'Activo') + '</td>' +
        '<td></td>' +
        '</tr>';
    }).join('');
  }

  function renderPagos(lista) {
    var tb = document.getElementById('tbodyPagos');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty">Sin pagos.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (p) {
      var monto = Number(p.monto || 0);
      return '<tr>' +
        '<td class="mono">' + escaparHtml(p.boleto || p.codigoBoleto || '') + '</td>' +
        '<td>' + escaparHtml(p.metodo || p.metodoPago || '') + '</td>' +
        '<td class="num">L ' + monto.toFixed(2) + '</td>' +
        '<td>' + escaparHtml(p.fecha || '') + '</td>' +
        '<td class="mono">' + escaparHtml(p.referencia || '') + '</td>' +
        '<td>' + badgeModulo(p.estado) + '</td>' +
        '</tr>';
    }).join('');
  }

  function renderConductores(lista) {
    var tb = document.getElementById('tbodyConductores');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty">Sin conductores.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (c) {
      var nombreCompleto = c.nombre || [c.Nombre, c.Apellido].filter(Boolean).join(' ') || '';
      var vence = c.vence || c.fechaVencimientoLicencia || '';
      var infoExtra = c.horarios ? (' title="Horarios: ' + escaparHtml(c.horarios) + '"') : '';
      return '<tr' + infoExtra + '>' +
        '<td>' + escaparHtml(nombreCompleto) + '</td>' +
        '<td class="mono">' + escaparHtml(c.identidad || '') + '</td>' +
        '<td class="mono">' + escaparHtml(c.licencia || '') + '</td>' +
        '<td>' + escaparHtml(vence) + '</td>' +
        '<td>' + badgeModulo(c.estado) + '</td>' +
        '<td></td>' +
        '</tr>';
    }).join('');
  }

  function renderMantenimiento(lista) {
    var tb = document.getElementById('tbodyMantenimiento');
    if (!tb) return;
    if (!Array.isArray(lista) || !lista.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty">Sin registros.</td></tr>';
      return;
    }
    tb.innerHTML = lista.map(function (m) {
      var costo = Number(m.costo || 0);
      return '<tr>' +
        '<td class="mono">' + escaparHtml(m.bus || m.placa || '') + '</td>' +
        '<td>' + escaparHtml(m.fecha || '') + '</td>' +
        '<td>' + escaparHtml(m.tipo || '') + '</td>' +
        '<td class="num">L ' + costo.toFixed(2) + '</td>' +
        '<td>' + badgeModulo(m.estado) + '</td>' +
        '<td></td>' +
        '</tr>';
    }).join('');
  }

  // ---- Auditoría ----
  var tbodyAuditoria = document.getElementById('tbodyAuditoria');

  function formatearValorAuditoria(val) {
    if (val == null) return '';
    if (typeof val === 'object') return JSON.stringify(val);
    return String(val);
  }

  function renderAuditoria(lista) {
    if (!tbodyAuditoria) return;
    if (!Array.isArray(lista) || !lista.length) {
      tbodyAuditoria.innerHTML = '<tr><td colspan="7" class="empty">Sin movimientos.</td></tr>';
      return;
    }
    tbodyAuditoria.innerHTML = lista.map(function (a) {
      var fecha = a.fecha || a.fechaHora || a.fechaCambio || '';
      var tabla = a.tabla || a.entidad || '';
      var accion = a.accion || a.operacion || '';
      var antes = formatearValorAuditoria(a.antes || a.valorAnterior || a.datosAnteriores);
      var despues = formatearValorAuditoria(a.despues || a.valorNuevo || a.datosNuevos);
      var usuario = a.usuario || a.empleado || '';
      var equipo = a.equipo || a.host || a.ip || '';
      return '<tr>' +
        '<td>' + escaparHtml(fecha) + '</td>' +
        '<td class="mono">' + escaparHtml(tabla) + '</td>' +
        '<td><span class="badge">' + escaparHtml(accion) + '</span></td>' +
        '<td class="mono" title="' + escaparHtml(antes) + '">' + escaparHtml(antes) + '</td>' +
        '<td class="mono" title="' + escaparHtml(despues) + '">' + escaparHtml(despues) + '</td>' +
        '<td>' + escaparHtml(usuario) + '</td>' +
        '<td class="mono">' + escaparHtml(equipo) + '</td>' +
        '</tr>';
    }).join('');
  }

  async function cargarAuditoria() {
    if (!tbodyAuditoria) return;
    try {
      var data = await apiFetch('/auditoria');
      if (!data) return;
      renderAuditoria(Array.isArray(data) ? data : data.auditoria);
    } catch (err) {
      mostrarFlash('No se pudo cargar la auditoría: ' + err.message, 'error');
    }
  }

  function llenarSelectTerminales(terminales) {
    var selOrigen = document.getElementById('selectOrigen');
    var selDestino = document.getElementById('selectDestino');
    if (!selOrigen && !selDestino) return;

    var lista = Array.isArray(terminales) ? terminales : [];
    var opciones = '<option value="">Seleccionar terminal…</option>' +
      lista.map(function (t) {
        var idTerm = t.idTerminal != null ? t.idTerminal : t.id;
        var texto = t.nombre + (t.ciudad ? (' (' + t.ciudad + ')') : '');
        return '<option value="' + escaparHtml(idTerm) + '">' + escaparHtml(texto) + '</option>';
      }).join('');

    if (selOrigen) selOrigen.innerHTML = opciones;
    if (selDestino) selDestino.innerHTML = opciones;
  }

  function llenarCombosOperativos(data) {
    if (!data) return;

    function llenar(id, lista, fnValor, fnTexto, placeholder) {
      var sel = document.getElementById(id);
      if (!sel) return;
      var arr = Array.isArray(lista) ? lista : [];
      sel.innerHTML = '<option value="">' + escaparHtml(placeholder || 'Seleccionar…') + '</option>' +
        arr.map(function (item) {
          return '<option value="' + escaparHtml(fnValor(item)) + '">' + escaparHtml(fnTexto(item)) + '</option>';
        }).join('');
    }

    llenar(
      'selectBusMantenimiento',
      data.buses,
      function (b) { return b.id; },
      function (b) { return (b.placa || '') + (b.modelo ? (' · ' + b.modelo) : ''); }
    );
    llenar(
      'selectRuta',
      data.rutas,
      function (r) { return r.id; },
      function (r) {
        var tramo = [r.origen, r.destino].filter(Boolean).join(' - ');
        return (r.nombre || '') + (tramo ? (' (' + tramo + ')') : '');
      }
    );
    llenar(
      'selectBus',
      data.buses,
      function (b) { return b.id; },
      function (b) { return (b.placa || '') + (b.capacidad ? (' (' + b.capacidad + ' as.)') : ''); }
    );
    llenar(
      'selectConductor',
      data.conductores,
      function (c) { return c.id; },
      function (c) { return c.nombre || ''; }
    );
  }

  // ---- Altas / inserciones de módulos ----
  var formConductor = document.getElementById('formConductor');
  if (formConductor) {
    formConductor.addEventListener('submit', async function (e) {
      e.preventDefault();
      var payload = formToJson(formConductor);
      if (!payload.fechaContratacion) delete payload.fechaContratacion;
      if (!payload.estado) payload.estado = 'Activo';
      try {
        await apiFetch('/conductores', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formConductor.reset();
        mostrarFlash('Conductor guardado correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al guardar conductor: ' + err.message, 'error');
      }
    });
  }

  var formRuta = document.getElementById('formRuta');
  if (formRuta) {
    formRuta.addEventListener('submit', async function (e) {
      e.preventDefault();
      var raw = formToJson(formRuta);
      var payload = {
        nombreRuta: raw.nombreRuta || '',
        terminalOrigen: raw.terminalOrigen ? Number(raw.terminalOrigen) : null,
        terminalDestino: raw.terminalDestino ? Number(raw.terminalDestino) : null,
        distanciaKm: raw.distanciaKm !== '' ? Number(raw.distanciaKm) : 0,
        duracionEstimada: raw.duracionEstimada || ''
      };
      try {
        await apiFetch('/rutas', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formRuta.reset();
        mostrarFlash('Ruta guardada correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al guardar ruta: ' + err.message, 'error');
      }
    });
  }

  var formTerminal = document.getElementById('formTerminal');
  if (formTerminal) {
    formTerminal.addEventListener('submit', async function (e) {
      e.preventDefault();
      var payload = formToJson(formTerminal);
      if (!payload.accion) payload.accion = 'terminal';
      try {
        await apiFetch('/rutas', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formTerminal.reset();
        mostrarFlash('Terminal guardada correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al guardar terminal: ' + err.message, 'error');
      }
    });
  }

  var formHorario = document.getElementById('formHorario');
  if (formHorario) {
    formHorario.addEventListener('submit', async function (e) {
      e.preventDefault();
      var raw = formToJson(formHorario);
      var payload = {
        idRuta: raw.idRuta ? Number(raw.idRuta) : null,
        idBus: raw.idBus ? Number(raw.idBus) : null,
        idConductor: raw.idConductor ? Number(raw.idConductor) : null,
        fechaSalida: raw.fechaSalida || '',
        horaSalida: raw.horaSalida || '',
        fechaLlegada: raw.fechaLlegada || '',
        horaLlegada: raw.horaLlegada || ''
      };
      try {
        await apiFetch('/horarios', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formHorario.reset();
        mostrarFlash('Horario guardado correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al guardar horario: ' + err.message, 'error');
      }
    });
  }

  var formCliente = document.getElementById('formCliente');
  if (formCliente) {
    formCliente.addEventListener('submit', async function (e) {
      e.preventDefault();
      var raw = formToJson(formCliente);
      var payload = {
        nombre: raw.nombre || '',
        apellido: raw.apellido || '',
        identidad: raw.identidad || '',
        telefono: raw.telefono || '',
        correo: raw.correo || '',
        direccion: raw.direccion || '',
        estado: 'Activo'
      };
      try {
        await apiFetch('/clientes', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formCliente.reset();
        mostrarFlash('Cliente guardado correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al guardar cliente: ' + err.message, 'error');
      }
    });
  }

  var formMantenimiento = document.getElementById('formMantenimiento');
  if (formMantenimiento) {
    formMantenimiento.addEventListener('submit', async function (e) {
      e.preventDefault();
      var raw = formToJson(formMantenimiento);
      var payload = {
        idBus: raw.idBus ? Number(raw.idBus) : null,
        fecha: raw.fecha || '',
        tipo: raw.tipo || '',
        descripcion: raw.descripcion || '',
        kilometraje: raw.kilometraje !== '' && raw.kilometraje != null ? Number(raw.kilometraje) : null,
        costo: raw.costo !== '' && raw.costo != null ? Number(raw.costo) : 0
      };
      try {
        await apiFetch('/mantenimiento', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formMantenimiento.reset();
        mostrarFlash('Mantenimiento registrado correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al guardar mantenimiento: ' + err.message, 'error');
      }
    });
  }

  var formPago = document.getElementById('formPago');
  if (formPago) {
    formPago.addEventListener('submit', async function (e) {
      e.preventDefault();
      var payload = formToJson(formPago);
      try {
        await apiFetch('/pagos', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formPago.reset();
        mostrarFlash('Pago registrado correctamente.');
        cargarModulosOperativos();
      } catch (err) {
        mostrarFlash('Error al registrar pago: ' + err.message, 'error');
      }
    });
  }

  // ---- Boletos ----
  var tbodyBoletos = document.getElementById('tbodyBoletos');
  var formVentaBoleto = document.getElementById('formVentaBoleto');
  var selHorario = document.getElementById('idHorario');
  var selCliente = document.getElementById('idCliente');
  var selAsiento = document.getElementById('idAsiento');

  function renderBoletos(lista) {
    if (!tbodyBoletos) return;
    if (!Array.isArray(lista) || !lista.length) {
      tbodyBoletos.innerHTML = '<tr><td colspan="7" class="empty">Aún no hay boletos.</td></tr>';
      return;
    }
    tbodyBoletos.innerHTML = lista.map(function (b) {
      var precioNum = Number(b.precio || 0);
      var estado = b.estado || 'Pagado';
      var estLower = String(estado).toLowerCase();
      var idBoleto = b.id != null ? b.id : (b.idBoleto != null ? b.idBoleto : '');
      var codigo = b.codigo || '';
      var puedeAnular = estLower !== 'anulado' && estLower !== 'reembolsado' && (idBoleto || codigo);
      var btnAnular = puedeAnular
        ? '<button type="button" class="btn sm btn-anular" data-id="' + escaparHtml(idBoleto) + '" data-codigo="' + escaparHtml(codigo) + '">Anular</button>'
        : '';
      return '<tr>' +
        '<td class="mono">' + escaparHtml(codigo) + '</td>' +
        '<td>' + escaparHtml(b.cliente || '') + '</td>' +
        '<td>' + escaparHtml(b.ruta || '') + (b.salida ? (' · ' + escaparHtml(b.salida)) : '') + '</td>' +
        '<td class="num">' + escaparHtml(b.asiento != null ? b.asiento : '') + '</td>' +
        '<td class="num">L ' + precioNum.toFixed(2) + '</td>' +
        '<td>' + badgeModulo(estado) + '</td>' +
        '<td>' + btnAnular + '</td>' +
        '</tr>';
    }).join('');
  }

  if (tbodyBoletos) {
    tbodyBoletos.addEventListener('click', async function (e) {
      var btn = e.target.closest('.btn-anular');
      if (!btn) return;
      var codigo = btn.dataset.codigo || '';
      var idBoleto = btn.dataset.id || '';
      if (!confirm('¿Anular el boleto ' + (codigo || idBoleto) + '?')) return;

      var payload = {
        accion: 'anular',
        idBoleto: idBoleto ? Number(idBoleto) : null,
        id: idBoleto ? Number(idBoleto) : null,
        codigo: codigo
      };

      try {
        await apiFetch('/boletos', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        mostrarFlash('Boleto anulado correctamente.');
        cargarBoletos();
        cargarDatosVentaBoletos();
        cargarDashboard();
      } catch (err) {
        mostrarFlash('Error al anular boleto: ' + err.message, 'error');
      }
    });
  }

  function llenarAsientosBoleto(asientos, totalAsientos) {
    if (!selAsiento) return;
    var ocupados = new Set();
    var disponibles = [];

    if (Array.isArray(asientos)) {
      asientos.forEach(function (a) {
        if (typeof a === 'object' && a !== null) {
          var num = a.numero != null ? a.numero : (a.asiento != null ? a.asiento : a.id);
          var libre = a.libre !== undefined ? a.libre : (String(a.estado || '').toLowerCase() !== 'ocupado');
          if (libre && num != null) disponibles.push({ valor: num, texto: 'Asiento #' + num });
          else if (num != null) ocupados.add(String(num));
        } else if (a != null) {
          disponibles.push({ valor: a, texto: 'Asiento #' + a });
        }
      });
    }

    if (!disponibles.length && Number(totalAsientos) > 0) {
      for (var i = 1; i <= Number(totalAsientos); i++) {
        if (!ocupados.has(String(i))) {
          disponibles.push({ valor: i, texto: 'Asiento #' + i });
        }
      }
    }

    selAsiento.innerHTML = '<option value="">Seleccionar asiento…</option>' +
      disponibles.map(function (d) {
        return '<option value="' + escaparHtml(d.valor) + '">' + escaparHtml(d.texto) + '</option>';
      }).join('');
  }

  async function cargarAsientosPorHorario(idHorario) {
    if (!selAsiento) return;
    if (!idHorario) {
      selAsiento.innerHTML = '<option value="">Seleccionar asiento…</option>';
      return;
    }
    try {
      var data = await apiFetch('/boletos/asientos?idHorario=' + encodeURIComponent(idHorario));
      if (Array.isArray(data)) {
        llenarAsientosBoleto(data, 0);
      } else if (data) {
        llenarAsientosBoleto(data.asientos || data.libres || [], data.capacidad || data.totalAsientos || 0);
      }
    } catch (_) {
      llenarAsientosBoleto([], 40);
    }
  }

  async function cargarDatosVentaBoletos() {
    if (!formVentaBoleto) return;
    try {
      var data = await apiFetch('/operaciones?modulo=todos');
      if (!data) return;

      if (selHorario && Array.isArray(data.horarios)) {
        selHorario.innerHTML = '<option value="">Seleccionar salida…</option>' +
          data.horarios.map(function (h) {
            var id = h.id != null ? h.id : h.idHorario;
            var salida = [h.fechaSalida || h.fecha, h.horaSalida || h.hora].filter(Boolean).join(' ') || (h.salida || '');
            var desc = (h.ruta || 'Horario #' + id) + (salida ? (' · ' + salida) : '');
            return '<option value="' + escaparHtml(id) + '">' + escaparHtml(desc) + '</option>';
          }).join('');
      }

      if (selCliente && Array.isArray(data.clientes)) {
        selCliente.innerHTML = '<option value="">Seleccionar cliente…</option>' +
          data.clientes.map(function (c) {
            var id = c.id != null ? c.id : c.idCliente;
            var nom = c.nombreCompleto || [c.nombre, c.apellido].filter(Boolean).join(' ') || ('Cliente #' + id);
            return '<option value="' + escaparHtml(id) + '">' + escaparHtml(nom) + '</option>';
          }).join('');
      }
    } catch (err) {
      mostrarFlash('No se pudieron cargar horarios o clientes: ' + err.message, 'error');
    }
  }

  if (selHorario) {
    selHorario.addEventListener('change', function () {
      cargarAsientosPorHorario(selHorario.value);
    });
  }

  async function cargarBoletos() {
    if (!tbodyBoletos) return;
    try {
      var data = await apiFetch('/boletos');
      if (!data) return;
      renderBoletos(Array.isArray(data) ? data : data.boletos);
    } catch (err) {
      mostrarFlash('No se pudieron cargar los boletos: ' + err.message, 'error');
    }
  }

  if (formVentaBoleto) {
    formVentaBoleto.addEventListener('submit', async function (e) {
      e.preventDefault();
      var raw = formToJson(formVentaBoleto);
      var payload = {
        accion: raw.accion || 'vender',
        idHorario: raw.idHorario ? Number(raw.idHorario) : null,
        idCliente: raw.idCliente ? Number(raw.idCliente) : null,
        idAsiento: raw.idAsiento ? Number(raw.idAsiento) : null,
        asiento: raw.idAsiento ? Number(raw.idAsiento) : null,
        precio: raw.precio !== '' ? Number(raw.precio) : 0,
        metodoPago: raw.metodoPago || 'Efectivo',
        referencia: raw.referencia || ''
      };

      try {
        await apiFetch('/boletos', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        formVentaBoleto.reset();
        if (selAsiento) selAsiento.innerHTML = '<option value="">Seleccionar asiento…</option>';
        mostrarFlash('Boleto emitido correctamente.');
        cargarBoletos();
        cargarDatosVentaBoletos();
        cargarDashboard();
      } catch (err) {
        mostrarFlash('Error al emitir boleto: ' + err.message, 'error');
      }
    });
  }

  // ---- Reportes ----
  document.querySelectorAll('form.report[data-reporte]').forEach(function (formRep) {
    var ultimoFormato = 'pdf';
    formRep.querySelectorAll('button[data-formato]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        ultimoFormato = btn.dataset.formato || 'pdf';
      });
    });

    formRep.addEventListener('submit', async function (e) {
      e.preventDefault();
      var submitter = e.submitter || formRep.querySelector('button[data-formato]');
      var formato = (submitter && submitter.dataset.formato) ? submitter.dataset.formato : ultimoFormato;
      var fd = new FormData(formRep);

      var params = new URLSearchParams();
      params.set('reporte', formRep.dataset.reporte);
      params.set('formato', formato);

      var fechaIni = (fd.get('fechaIni') || '').toString().trim();
      var fechaFin = (fd.get('fechaFin') || '').toString().trim();
      if (fechaIni) params.set('fechaIni', fechaIni);
      if (fechaFin) params.set('fechaFin', fechaFin);

      try {
        var resp = await fetch(API + '/reportes?' + params.toString(), {
          method: 'GET',
          headers: headersApi()
        });
        if (!resp.ok) {
          throw new Error('Error HTTP ' + resp.status);
        }
        var blob = await resp.blob();
        var urlBlob = URL.createObjectURL(blob);
        var ext = formato === 'csv' ? 'csv' : 'pdf';
        var nombreArchivo = formRep.dataset.reporte + '.' + ext;

        if (formato === 'pdf') {
          window.open(urlBlob, '_blank');
        } else {
          var a = document.createElement('a');
          a.href = urlBlob;
          a.download = nombreArchivo;
          document.body.appendChild(a);
          a.click();
          a.remove();
        }
        setTimeout(function () {
          URL.revokeObjectURL(urlBlob);
        }, 15000);
      } catch (err) {
        mostrarFlash('No se pudo generar el reporte: ' + err.message, 'error');
      }
    });
  });

  async function cargarModulosOperativos() {
    var tieneModulo =
      document.getElementById('tbodyHorarios') ||
      document.getElementById('tbodyRutas') ||
      document.getElementById('tbodyTerminales') ||
      document.getElementById('tbodyClientes') ||
      document.getElementById('tbodyPagos') ||
      document.getElementById('tbodyMantenimiento') ||
      document.getElementById('tbodyConductores') ||
      document.getElementById('selectBusMantenimiento') ||
      document.getElementById('selectRuta') ||
      document.getElementById('selectBus') ||
      document.getElementById('selectConductor');

    if (!tieneModulo) return;

    try {
      var data = await apiFetch('/operaciones?modulo=todos');
      if (!data) return;
      renderHorarios(data.horarios);
      renderRutas(data.rutas);
      renderTerminales(data.terminales);
      renderClientes(data.clientes);
      renderPagos(data.pagos);
      renderMantenimiento(data.mantenimientos);
      renderConductores(data.conductores);
      llenarSelectTerminales(data.terminales);
      llenarCombosOperativos(data);
    } catch (err) {
      mostrarFlash('No se pudieron cargar los datos del módulo: ' + err.message, 'error');
    }
  }

  // ---- Inicialización ----
  if (tbodyBuses) cargarBuses();
  if (tbodyBoletos) cargarBoletos();
  if (tbodyAuditoria) cargarAuditoria();
  if (formVentaBoleto) cargarDatosVentaBoletos();
  cargarDashboard();
  cargarModulosOperativos();
})();
