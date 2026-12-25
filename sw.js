// body_make 版 202612251716 : 控えからすぐ開く(電波が無くても開ける)。新しい版は、このファイルが変わったときに裏で全部取り直す。古い入れ物の掃除は body_make- で始まるものだけ(他のアプリの入れ物は消さない)
var CACHE = "body_make-202612251716";
var FILES = ["./", "./index.html", "./manifest.webmanifest", "./icon-192.png", "./icon-512.png"];
var OWN = FILES.map(function (f) { return new URL(f, self.location).pathname; });
self.addEventListener("install", function (e) {
  e.waitUntil(caches.open(CACHE).then(function (c) { return c.addAll(FILES.map(function (f) { return new Request(f, { cache: "reload" }); })); }));
  self.skipWaiting();
});
self.addEventListener("activate", function (e) {
  e.waitUntil(caches.keys().then(function (ks) {
    return Promise.all(ks.filter(function (k) { return k.indexOf("body_make-") === 0 && k !== CACHE; }).map(function (k) { return caches.delete(k); }));
  }).then(function () { return self.clients.claim(); }));
});
self.addEventListener("fetch", function (e) {
  var u = new URL(e.request.url);
  if (e.request.method !== "GET" || u.origin !== self.location.origin) return;   // Google などへの通信は保存しない
  if (OWN.indexOf(u.pathname) >= 0) {   // このアプリのファイル: 控えが先
    e.respondWith(caches.open(CACHE).then(function (c) { return c.match(u.pathname); }).then(function (r) { return r || fetch(e.request); }));
    return;
  }
  e.respondWith(   // それ以外(同じ住所のほかのページなど): 通信が先
    fetch(e.request).then(function (r) {
      var copy = r.clone();
      caches.open(CACHE).then(function (c) { c.put(e.request, copy); });
      return r;
    }).catch(function () { return caches.match(e.request); })
  );
});
