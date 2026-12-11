document.addEventListener("DOMContentLoaded", function () {
    const registerForm = document.getElementById("registerForm");
    if (registerForm) {
        registerForm.addEventListener("submit", function (event) {
            let isValid = true;

            const fullName = document.getElementById("fullName").value.trim();
            const username = document.getElementById("username").value.trim();
            const password = document.getElementById("password").value;
            const confirmPassword = document.getElementById("confirmPassword").value;

            document.getElementById("fullNameError").textContent = "";
            document.getElementById("usernameError").textContent = "";
            document.getElementById("passwordError").textContent = "";
            document.getElementById("confirmPasswordError").textContent = "";

            if (fullName === "" || fullName.length > 50) {
                document.getElementById("fullNameError").textContent = "Nama lengkap wajib diisi (maks. 50 karakter).";
                isValid = false;
            }

            if (username.length < 4 || username.length > 50 || username.includes(" ")) {
                document.getElementById("usernameError").textContent = "Username harus 4-50 karakter tanpa spasi.";
                isValid = false;
            }

            if (password.length < 6) {
                document.getElementById("passwordError").textContent = "Password minimal 6 karakter.";
                isValid = false;
            } else if (new TextEncoder().encode(password).length > 72) {
                document.getElementById("passwordError").textContent = "Password maksimal 72 byte.";
                isValid = false;
            }

            if (password !== confirmPassword) {
                document.getElementById("confirmPasswordError").textContent = "Konfirmasi password tidak sama.";
                isValid = false;
            }

            if (!isValid) {
                event.preventDefault();
            }
        });
    }

    const loginForm = document.getElementById("loginForm");
    if (loginForm) {
        loginForm.addEventListener("submit", function (event) {
            let isValid = true;
            const username = document.getElementById("loginUsername").value.trim();
            const password = document.getElementById("loginPassword").value;

            document.getElementById("loginUsernameError").textContent = "";
            document.getElementById("loginPasswordError").textContent = "";

            if (username === "") {
                document.getElementById("loginUsernameError").textContent = "Username wajib diisi.";
                isValid = false;
            }

            if (password === "") {
                document.getElementById("loginPasswordError").textContent = "Password wajib diisi.";
                isValid = false;
            } else if (new TextEncoder().encode(password).length > 72) {
                document.getElementById("loginPasswordError").textContent = "Password maksimal 72 byte.";
                isValid = false;
            }

            if (!isValid) {
                event.preventDefault();
            }
        });
    }
});