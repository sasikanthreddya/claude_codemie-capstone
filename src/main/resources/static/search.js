(function () {
  'use strict';

  // CAL-2 lookup. The server is the single authority for validation and normalisation; this script only
  // submits the raw text and renders the outcome. All server-provided text is inserted with textContent
  // (never parsed as markup), and nothing here sets an inline style (CSP: style-src 'self').

  var form = document.getElementById('search-form');
  var input = document.getElementById('search-phone');
  var searchButton = document.getElementById('search');
  var invalidMessage = document.getElementById('search-invalid');
  var resultMessage = document.getElementById('search-result');
  var notFoundMessage = document.getElementById('search-not-found');
  var errorMessage = document.getElementById('search-error');
  var saveForm = document.getElementById('contact-form'); // may be null; the search must still work

  if (!form || !input || !searchButton
      || !invalidMessage || !resultMessage || !notFoundMessage || !errorMessage) {
    return;
  }

  var GENERIC_ERROR = 'Something went wrong. Please try again.';

  // Each submit, input edit or Save submit bumps the counter; a response that arrives after the counter
  // changed is stale and is not rendered (DR-008).
  var sequence = 0;

  function show(element, text) {
    element.textContent = text;
    element.hidden = false;
  }

  function hide(element) {
    element.textContent = '';
    element.hidden = true;
  }

  function clearInvalidState() {
    input.removeAttribute('aria-invalid');
    input.removeAttribute('aria-describedby');
  }

  function clearRegions() {
    hide(invalidMessage);
    hide(resultMessage);
    hide(notFoundMessage);
    hide(errorMessage);
    clearInvalidState();
  }

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    if (searchButton.disabled) {
      return;
    }
    clearRegions();
    sequence += 1;
    var mine = sequence;
    searchButton.disabled = true;

    fetch('/api/contacts/lookup', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ number: input.value })
    })
      .then(function (response) {
        return response.json().catch(function () { return null; }).then(function (data) {
          if (mine !== sequence) {
            return;
          }
          if (response.status === 200 && data && data.found === true) {
            show(resultMessage, data.name);
          } else if (response.status === 200 && data && data.found === false) {
            show(notFoundMessage, data.message);
          } else if (response.status === 400 && data && data.code === 'VALIDATION_ERROR') {
            show(invalidMessage, data.message);
            input.setAttribute('aria-invalid', 'true');
            input.setAttribute('aria-describedby', invalidMessage.id);
          } else {
            show(errorMessage, GENERIC_ERROR);
          }
        });
      })
      .catch(function () {
        if (mine === sequence) {
          show(errorMessage, GENERIC_ERROR);
        }
      })
      .then(function () {
        searchButton.disabled = false;
        if (mine === sequence) {
          input.focus();
        }
      });
  });

  // Editing the number invalidates whatever is on screen and any search still in flight.
  input.addEventListener('input', function () {
    sequence += 1;
    clearRegions();
  });

  // Stale-result guard: a Save submit hides the search result and ignores a search still in flight, so a
  // "No name found" shown before a Save of that very number is not left next to "Contact saved".
  if (saveForm) {
    saveForm.addEventListener('submit', function () {
      sequence += 1;
      clearRegions();
    }, true);
  }
})();
