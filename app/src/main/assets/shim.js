// chrome.* 相容層:讓原本的 popup.js / settings.js 在 Android WebView 內直接運作
(function () {
  const listeners = [];
  const pending = {};
  let seq = 0;

  window.chrome = window.chrome || {};

  chrome.storage = {
    local: {
      get(keys, cb) {
        const arr = keys == null ? [] : (Array.isArray(keys) ? keys : [keys]);
        const obj = JSON.parse(Android.storageGet(JSON.stringify(arr)));
        if (cb) { cb(obj); return; }
        return Promise.resolve(obj);
      },
      set(items, cb) {
        const out = {};
        Object.keys(items).forEach(k => {
          const v = JSON.stringify(items[k]);
          if (v !== undefined) out[k] = v;
        });
        Android.storageSet(JSON.stringify(out));
        if (cb) cb();
        return Promise.resolve();
      }
    },
    onChanged: { addListener(fn) { listeners.push(fn); } }
  };

  window.__storageChanged = function (json) {
    const o = JSON.parse(json);
    const changes = {};
    Object.keys(o).forEach(k => { changes[k] = { newValue: o[k] }; });
    listeners.forEach(fn => { try { fn(changes); } catch (e) { console.error(e); } });
  };

  chrome.tabs = {
    create(opts) {
      const url = opts.url;
      if (/^https?:/i.test(url)) Android.openUrl(url);
      else location.href = url;
      return Promise.resolve();
    }
  };

  chrome.runtime = {
    sendMessage(msg) {
      if (msg && msg.action === 'checkNow') Android.checkNow('manual');
      else if (msg && msg.action === 'refresh') Android.checkNow('refresh');
      return Promise.resolve({ ok: true });
    },
    getURL(p) { return p; }
  };

  // 網頁 fetch 會被 CORS 擋,改由原生端代為請求
  const nativeFetch = window.fetch ? window.fetch.bind(window) : null;
  window.fetch = function (url, opts) {
    url = String(url);
    if (!/^https?:/i.test(url) && nativeFetch) return nativeFetch(url, opts);
    return new Promise((resolve, reject) => {
      const id = ++seq;
      pending[id] = { resolve, reject };
      Android.httpGet(id, url, JSON.stringify((opts && opts.headers) || {}));
    });
  };
  window.__fetchDone = function (id, status, body, err) {
    const p = pending[id];
    if (!p) return;
    delete pending[id];
    if (err) { p.reject(new Error(err)); return; }
    p.resolve({
      ok: status >= 200 && status < 300,
      status: status,
      text: () => Promise.resolve(body),
      json: () => Promise.resolve(JSON.parse(body))
    });
  };
})();
