/* Sammy Sports | Cliente de API
 *
 * Expone:
 *   SammyAPI.login / register / logout / me / forgotPassword / verifyCode /
 *   resetPassword / createQuote
 *   SammySession.get() / token() / isLogged() / hasRole() / set() / clear()
 *   ApiError (status, code, fields)
 *
 * Contrato completo de endpoints: docs/API_CONTRATO.md
 */
(function () {
  var C = window.SAMMY_CONFIG;
  var TOKEN_KEY = 'sammy_token';
  var USER_KEY = 'sammy_user';

  /* ---------- Errores ---------- */
  function ApiError(message, opts) {
    opts = opts || {};
    var e = new Error(message);
    e.name = 'ApiError';
    e.status = opts.status || 0;
    e.code = opts.code || '';
    e.fields = opts.fields || null; // { campo: 'mensaje' }
    return e;
  }

  function mensajePorEstado(status) {
    if (status === 400 || status === 422) return 'Revisa los datos e inténtalo de nuevo.';
    if (status === 401) return 'Correo o contraseña incorrectos.';
    if (status === 403) return 'No tienes permiso para hacer esto.';
    if (status === 404) return 'No encontramos lo que buscabas.';
    if (status === 409) return 'Ese registro ya existe.';
    if (status === 429) return 'Demasiados intentos. Espera un momento e inténtalo de nuevo.';
    if (status >= 500) return 'El servidor tuvo un problema. Inténtalo más tarde.';
    return 'No se pudo completar la solicitud.';
  }

  /* ---------- Sesión ---------- */
  // "Recordarme" -> localStorage; si no, sessionStorage (se borra al cerrar la pestaña).
  function leer(k) {
    try { return sessionStorage.getItem(k) || localStorage.getItem(k); } catch (_) { return null; }
  }
  var Session = {
    token: function () { return leer(TOKEN_KEY); },
    get: function () {
      try { return JSON.parse(leer(USER_KEY)); } catch (_) { return null; }
    },
    isLogged: function () { return !!(Session.token() || (C.USE_COOKIES && Session.get())); },
    hasRole: function (rol) { var u = Session.get(); return !!u && u.role === rol; },
    set: function (token, user, recordar) {
      Session.clear();
      var st = recordar ? localStorage : sessionStorage;
      try {
        if (token) st.setItem(TOKEN_KEY, token);
        st.setItem(USER_KEY, JSON.stringify(user));
      } catch (_) { /* almacenamiento bloqueado */ }
    },
    clear: function () {
      [sessionStorage, localStorage].forEach(function (st) {
        try { st.removeItem(TOKEN_KEY); st.removeItem(USER_KEY); } catch (_) {}
      });
    }
  };

  /* ---------- HTTP ---------- */
  async function request(method, path, body, opts) {
    opts = opts || {};
    if (C.USE_MOCK) return mock(method, path, body, opts);

    var headers = { Accept: 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    var token = Session.token();
    if (token && opts.auth !== false && !C.USE_COOKIES) headers.Authorization = 'Bearer ' + token;

    var ctrl = new AbortController();
    var timer = setTimeout(function () { ctrl.abort(); }, C.TIMEOUT_MS);
    var res;
    try {
      res = await fetch(C.API_BASE_URL + path, {
        method: method,
        headers: headers,
        body: body !== undefined ? JSON.stringify(body) : undefined,
        credentials: C.USE_COOKIES ? 'include' : 'same-origin',
        signal: ctrl.signal
      });
    } catch (e) {
      throw ApiError(
        e && e.name === 'AbortError'
          ? 'El servidor tardó demasiado en responder.'
          : 'No hay conexión con el servidor. Inténtalo de nuevo.',
        { code: 'NETWORK' }
      );
    } finally {
      clearTimeout(timer);
    }

    var data = null;
    var texto = await res.text();
    if (texto) { try { data = JSON.parse(texto); } catch (_) { data = null; } }

    if (!res.ok) {
      // 401 con sesión activa = token vencido. En login (auth:false) no aplica.
      if (res.status === 401 && opts.auth !== false) {
        Session.clear();
        window.dispatchEvent(new Event('sammy:session-expired'));
      }
      throw ApiError((data && data.message) || mensajePorEstado(res.status), {
        status: res.status,
        code: data && data.code,
        fields: data && data.errors
      });
    }
    return data;
  }

  /* ---------- Endpoints ---------- */
  var API = {
    login: function (email, password) {
      return request('POST', '/auth/login', { email: email, password: password }, { auth: false });
    },
    register: function (d) {
      return request('POST', '/auth/register', d, { auth: false });
    },
    logout: function () {
      return request('POST', '/auth/logout', {}).catch(function () {});
    },
    me: function () { return request('GET', '/auth/me'); },
    forgotPassword: function (email) {
      return request('POST', '/auth/forgot-password', { email: email }, { auth: false });
    },
    verifyCode: function (email, code) {
      return request('POST', '/auth/verify-code', { email: email, code: code }, { auth: false });
    },
    resetPassword: function (email, resetToken, password) {
      return request('POST', '/auth/reset-password',
        { email: email, resetToken: resetToken, password: password }, { auth: false });
    },
    createQuote: function (payload) {
      return request('POST', '/quotes', payload, { auth: false });
    },
    // Petición autenticada genérica (la usa el panel admin: pedidos, etc.)
    http: function (method, path, body) { return request(method, path, body); }
  };

  /* =========================================================
   *  MODO DEMO (USE_MOCK: true)
   *  Simula la API con localStorage. NO es seguro: solo desarrollo.
   *  Usuario demo: admin@sammysports.com / Admin12345
   * ========================================================= */
  var DB_KEY = 'sammy_mock_db';

  function esperar(ms) { return new Promise(function (r) { setTimeout(r, ms); }); }

  async function sha(texto) {
    try {
      var buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(texto));
      return Array.from(new Uint8Array(buf)).map(function (b) { return b.toString(16).padStart(2, '0'); }).join('');
    } catch (_) { return 'x' + btoa(unescape(encodeURIComponent(texto))); }
  }

  async function dbLeer() {
    var db = null;
    try { db = JSON.parse(localStorage.getItem(DB_KEY)); } catch (_) {}
    if (!db || !Array.isArray(db.users)) {
      db = {
        users: [{ id: 1, name: 'Administrador', email: 'admin@sammysports.com',
                  phone: '', role: 'admin', hash: await sha('Admin12345') }],
        codes: {}, resets: {}, quotes: []
      };
    }
    return db;
  }
  function dbGuardar(db) { try { localStorage.setItem(DB_KEY, JSON.stringify(db)); } catch (_) {} }
  function publico(u) { return { id: u.id, name: u.name, email: u.email, phone: u.phone, role: u.role }; }
  function normEmail(e) { return String(e || '').trim().toLowerCase(); }
  function aleatorio() { return Array.from(crypto.getRandomValues(new Uint8Array(16)))
    .map(function (b) { return b.toString(16).padStart(2, '0'); }).join(''); }

  async function mock(method, path, body, opts) {
    await esperar(350);
    var db = await dbLeer();
    var ruta = method + ' ' + path;
    var u;

    switch (ruta) {
      case 'POST /auth/login': {
        u = db.users.find(function (x) { return x.email === normEmail(body.email); });
        if (!u || u.hash !== await sha(body.password)) {
          throw ApiError('Correo o contraseña incorrectos.', { status: 401 });
        }
        var token = 'mock.' + aleatorio();
        db.sessions = db.sessions || {};
        db.sessions[token] = u.id;
        dbGuardar(db);
        return { token: token, user: publico(u) };
      }
      case 'POST /auth/register': {
        var email = normEmail(body.email);
        if (db.users.some(function (x) { return x.email === email; })) {
          throw ApiError('Ya existe una cuenta con ese correo.', { status: 409, fields: { email: 'Correo ya registrado.' } });
        }
        u = { id: Date.now(), name: body.name, email: email, phone: body.phone, role: 'customer', hash: await sha(body.password) };
        db.users.push(u);
        dbGuardar(db);
        return { user: publico(u) };
      }
      case 'GET /auth/me': {
        var id = db.sessions && db.sessions[Session.token()];
        u = db.users.find(function (x) { return x.id === id; });
        if (!u) { Session.clear(); throw ApiError('Sesión vencida.', { status: 401 }); }
        return { user: publico(u) };
      }
      case 'POST /auth/logout': {
        if (db.sessions) { delete db.sessions[Session.token()]; dbGuardar(db); }
        return {};
      }
      case 'POST /auth/forgot-password': {
        // Respuesta idéntica exista o no el correo (evita enumerar usuarios).
        var mail = normEmail(body.email);
        var res = { message: 'Si el correo está registrado, te enviamos un código de 6 dígitos.' };
        if (db.users.some(function (x) { return x.email === mail; })) {
          var code = String(Math.floor(100000 + Math.random() * 900000));
          db.codes[mail] = { code: code, expires: Date.now() + 10 * 60 * 1000 };
          dbGuardar(db);
          res.devCode = code; // SOLO en modo demo: no hay correo real
          console.info('[Sammy demo] Código de recuperación para ' + mail + ': ' + code);
        }
        return res;
      }
      case 'POST /auth/verify-code': {
        var m = normEmail(body.email);
        var c = db.codes[m];
        if (!c || c.expires < Date.now() || c.code !== String(body.code)) {
          throw ApiError('El código es incorrecto o venció.', { status: 400, code: 'INVALID_CODE' });
        }
        delete db.codes[m];
        var rt = aleatorio();
        db.resets[rt] = { email: m, expires: Date.now() + 10 * 60 * 1000 };
        dbGuardar(db);
        return { resetToken: rt };
      }
      case 'POST /auth/reset-password': {
        var r = db.resets[body.resetToken];
        if (!r || r.expires < Date.now() || r.email !== normEmail(body.email)) {
          throw ApiError('El enlace de recuperación venció. Solicita un código nuevo.', { status: 400, code: 'INVALID_RESET' });
        }
        u = db.users.find(function (x) { return x.email === r.email; });
        u.hash = await sha(body.password);
        delete db.resets[body.resetToken];
        dbGuardar(db);
        return { message: 'Contraseña actualizada.' };
      }
      case 'POST /quotes': {
        var n = db.quotes.length + 1;
        var q = { id: 'COT-' + String(n).padStart(6, '0'), status: 'received',
                  createdAt: new Date().toISOString(), payload: body };
        db.quotes.push(q);
        dbGuardar(db);
        return { id: q.id, status: q.status, createdAt: q.createdAt };
      }
    }
    throw ApiError('Ruta no implementada en modo demo: ' + ruta, { status: 404 });
  }

  window.ApiError = ApiError;
  window.SammySession = Session;
  window.SammyAPI = API;
})();
