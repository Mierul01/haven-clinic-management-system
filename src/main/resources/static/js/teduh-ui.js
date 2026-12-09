// Shared pop-ups and loading screen for every Teduh page.
(function () {
  var MARK = '<span class="teduh-mark" aria-hidden="true"></span>';
  var DANGER_MARK = '<span class="teduh-mark is-danger" aria-hidden="true"></span>';

  // Teduh.ask({title, text, confirm, cancel, danger}) returns a promise of true/false.
  function ask(o) {
    if (typeof Swal === 'undefined') return Promise.resolve(window.confirm(o.title));
    return Swal.fire({
      titleText: o.title,
      text: o.text || '',
      icon: 'info',
      iconHtml: o.danger ? DANGER_MARK : MARK,
      showCancelButton: true,
      confirmButtonText: o.confirm || 'OK',
      cancelButtonText: o.cancel || 'Cancel',
      reverseButtons: true,
      focusCancel: !!o.danger,
      buttonsStyling: false,
      customClass: {
        container: 'teduh-wrap',
        popup: 'teduh-pop',
        icon: 'teduh-icon',
        confirmButton: 'teduh-btn teduh-ok' + (o.danger ? ' is-danger' : ''),
        cancelButton: 'teduh-btn teduh-cancel'
      }
    }).then(function (r) { return r.isConfirmed; });
  }

  // Loading screen, shown only if the next page takes longer than 250ms.
  var box, timer;
  function build() {
    box = document.createElement('div');
    box.className = 'teduh-load';
    box.setAttribute('role', 'status');
    box.setAttribute('aria-live', 'polite');
    box.innerHTML = '<div class="teduh-load-card">' + MARK + '<span class="teduh-load-text">Loading</span></div>';
    document.body.appendChild(box);
  }
  function loading(text) {
    if (!box) build();
    box.querySelector('.teduh-load-text').textContent = text || 'Loading';
    clearTimeout(timer);
    timer = setTimeout(function () { box.classList.add('on'); }, 250);
  }
  function done() {
    clearTimeout(timer);
    if (box) box.classList.remove('on');
  }

  // Coming back with the browser's Back button must never leave the screen stuck.
  window.addEventListener('pageshow', done);

  // Saving a form. Runs after the page's own handlers, so a cancelled confirm shows nothing.
  window.addEventListener('submit', function (e) {
    if (e.defaultPrevented || e.target.target === '_blank') return;
    var f = e.target;
    loading(f.dataset.loading || ((f.method || 'get').toLowerCase() === 'get' ? 'Loading' : 'Saving'));
  });

  // Moving to another page of the site.
  document.addEventListener('click', function (e) {
    var a = e.target.closest('a[href]');
    if (!a || e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    if (a.target === '_blank' || a.hasAttribute('download') || a.dataset.noLoad !== undefined) return;
    var url = new URL(a.href, location.href);
    if (url.origin !== location.origin) return;
    if (url.pathname === location.pathname && url.search === location.search && url.hash) return;
    loading('Loading');
  });

  window.Teduh = { ask: ask, loading: loading, done: done };
})();
