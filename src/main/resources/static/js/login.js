const form = document.querySelector("#login-form");
const password = document.querySelector("#password");
const passwordToggle = document.querySelector("#password-toggle");
const submitButton = document.querySelector("#login-submit");
const statusMessage = document.querySelector("#login-status");

passwordToggle?.addEventListener("click", () => {
    const mostrar = password.type === "password";
    password.type = mostrar ? "text" : "password";
    passwordToggle.textContent = mostrar ? "Ocultar" : "Mostrar";
    passwordToggle.setAttribute("aria-pressed", String(mostrar));
    password.focus();
});

form?.addEventListener("submit", () => {
    if (!form.reportValidity()) {
        return;
    }
    submitButton.disabled = true;
    submitButton.textContent = "Verificando acesso…";
    statusMessage.textContent = "Verificando suas credenciais.";
});
