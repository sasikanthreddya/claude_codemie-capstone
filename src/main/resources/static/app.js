(function () {
  'use strict';

  // The server is the single authority for validation; this script only submits and renders.
  // All server-provided text is inserted with textContent, never innerHTML.

  var form = document.getElementById('contact-form');
  var saveButton = document.getElementById('save');
  var phone = document.getElementById('phone');
  var name = document.getElementById('name');
  var numberError = document.getElementById('number-error');
  var nameError = document.getElementById('name-error');
  var statusMessage = document.getElementById('status-message');
  var duplicateMessage = document.getElementById('duplicate-message');
  var errorMessage = document.getElementById('error-message');

  var GENERIC_ERROR = 'Something went wrong. Please try again.';

  function show(element, text) {
    element.textContent = text;
    element.hidden = false;
  }

  function hide(element) {
    element.textContent = '';
    element.hidden = true;
  }

  function clearFieldError(input, errorElement) {
    hide(errorElement);
    input.removeAttribute('aria-invalid');
    input.removeAttribute('aria-describedby');
  }

  function showFieldError(input, errorElement, text) {
    show(errorElement, text);
    input.setAttribute('aria-invalid', 'true');
    input.setAttribute('aria-describedby', errorElement.id);
  }

  function clearMessages() {
    hide(statusMessage);
    hide(duplicateMessage);
    hide(errorMessage);
    clearFieldError(phone, numberError);
    clearFieldError(name, nameError);
  }

  function handleValidationErrors(errors) {
    var firstInvalid = null;
    if (errors.number) {
      showFieldError(phone, numberError, errors.number);
      firstInvalid = phone;
    }
    if (errors.name) {
      showFieldError(name, nameError, errors.name);
      if (!firstInvalid) {
        firstInvalid = name;
      }
    }
    if (firstInvalid) {
      firstInvalid.focus();
      return true;
    }
    return false;
  }

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    clearMessages();
    saveButton.disabled = true;

    fetch('/api/contacts', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ number: phone.value, name: name.value })
    })
      .then(function (response) {
        return response.json().catch(function () { return null; }).then(function (data) {
          if (response.status === 201 && data) {
            show(statusMessage, data.message);
            phone.value = '';
            name.value = '';
            phone.focus();
          } else if (response.status === 409 && data) {
            show(duplicateMessage, data.message);
          } else if (response.status === 400 && data && data.errors && handleValidationErrors(data.errors)) {
            return;
          } else {
            show(errorMessage, GENERIC_ERROR);
          }
        });
      })
      .catch(function () {
        show(errorMessage, GENERIC_ERROR);
      })
      .then(function () {
        saveButton.disabled = false;
      });
  });
})();
