const authMessage = document.getElementById("authMessage");
const loginForm = document.getElementById("loginForm");
const signupForm = document.getElementById("signupForm");
const otpForm = document.getElementById("otpForm");

// Show a status banner on the auth card
function showAuthMessage(text, type) {
    if (!authMessage) {
        return;
    }

    authMessage.textContent = text;
    authMessage.className = "alert alert-" + type;
}

// Redirect logged-in users away from login, signup, and OTP pages
async function redirectIfLoggedIn() {
    try {
        const response = await fetch("/api/users/me");
        if (response.ok) {
            const user = await response.json();
            window.location.href = getDashboardUrl(user.role);
        }
    } catch (error) {
        // Stay on auth page if session check fails
    }
}

// Toggle password visibility
const showLoginPassword = document.getElementById("showLoginPassword");
const loginPassword = document.getElementById("loginPassword");
if (showLoginPassword && loginPassword) {
    showLoginPassword.addEventListener("change", function () {
        loginPassword.type = showLoginPassword.checked ? "text" : "password";
    });
}

const showSignupPassword = document.getElementById("showSignupPassword");
const signupPassword = document.getElementById("signupPassword");
const confirmPassword = document.getElementById("confirmPassword");
if (showSignupPassword && signupPassword && confirmPassword) {
    showSignupPassword.addEventListener("change", function () {
        const type = showSignupPassword.checked ? "text" : "password";
        signupPassword.type = type;
        confirmPassword.type = type;
    });
}

// Handle login page
if (loginForm) {
    const params = new URLSearchParams(window.location.search);
    if (params.get("verified") === "true") {
        showAuthMessage("Email verified! You can now log in.", "success");
    } else if (params.get("registered") === "true") {
        showAuthMessage("Account created successfully. Please verify your OTP or log in.", "success");
    }

    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const email = document.getElementById("loginEmail").value.trim();
        const password = loginPassword.value;
        const submitBtn = document.getElementById("loginSubmitBtn");
        const verifyWrap = document.getElementById("verifyLinkWrap");
        const verifyLink = document.getElementById("verifyOtpLink");

        if (verifyWrap) {
            verifyWrap.classList.add("hidden");
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Logging in...";

        try {
            const response = await fetch("/api/users/login", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email: email, password: password })
            });

            const data = await response.json();
            if (!response.ok) {
                showAuthMessage(data.message || "Invalid email or password.", "error");
                if (data.requiresVerification && verifyWrap && verifyLink) {
                    verifyLink.href = "/verify-otp.html?email=" + encodeURIComponent(data.email || email);
                    verifyWrap.classList.remove("hidden");
                }
                return;
            }

            window.location.href = getDashboardUrl(data.role);
        } catch (error) {
            console.error("Login error:", error);
            showAuthMessage("Unable to log in right now. Please try again.", "error");
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Log In";
        }
    });
}

// Handle signup submission and role-specific inputs
if (signupForm) {
    const userRoleSelect = document.getElementById("userRole");
    const studentFieldsGroup = document.getElementById("studentFieldsGroup");
    const clubFieldsGroup = document.getElementById("clubFieldsGroup");
    const rollNoInput = document.getElementById("rollNo");
    const courseInput = document.getElementById("course");
    const batchInput = document.getElementById("batch");
    const clubIdInput = document.getElementById("clubId");
    const fullNameLabel = document.getElementById("fullNameLabel");
    const fullNameInput = document.getElementById("fullName");
    const signupEmailInput = document.getElementById("signupEmail");
    const signupVerifyWrap = document.getElementById("signupVerifyLinkWrap");
    const signupVerifyLink = document.getElementById("signupVerifyLink");

    function syncRoleFields() {
        const isClub = userRoleSelect && userRoleSelect.value === "ORGANIZER";

        if (studentFieldsGroup) {
            studentFieldsGroup.classList.toggle("hidden", isClub);
        }
        if (clubFieldsGroup) {
            clubFieldsGroup.classList.toggle("hidden", !isClub);
        }

        [rollNoInput, courseInput, batchInput].forEach(function (field) {
            if (field) {
                field.disabled = isClub;
                field.required = !isClub;
            }
        });

        if (clubIdInput) {
            clubIdInput.disabled = !isClub;
            clubIdInput.required = isClub;
        }

        if (fullNameLabel) {
            fullNameLabel.textContent = isClub ? "Club / Coordinator Name" : "Full Name";
        }
        if (fullNameInput) {
            fullNameInput.placeholder = isClub ? "e.g., Coding Club" : "Enter your full name";
        }
        if (signupEmailInput) {
            signupEmailInput.placeholder = isClub ? "club@college.edu" : "student@college.edu";
        }
    }

    if (userRoleSelect) {
        userRoleSelect.addEventListener("change", syncRoleFields);
        syncRoleFields();
    }

    signupForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const fullName = fullNameInput.value.trim();
        const email = signupEmailInput.value.trim();
        const role = userRoleSelect.value;
        const password = signupPassword.value;
        const confirm = confirmPassword.value;
        const rollNo = rollNoInput ? rollNoInput.value.trim() : "";
        const course = courseInput ? courseInput.value.trim() : "";
        const batch = batchInput ? batchInput.value.trim() : "";
        const clubId = clubIdInput ? clubIdInput.value.trim() : "";
        const submitBtn = document.getElementById("signupSubmitBtn");

        if (signupVerifyWrap) {
            signupVerifyWrap.classList.add("hidden");
        }

        if (role === "STUDENT" && (!rollNo || !course || !batch)) {
            showAuthMessage("Please enter your Roll No, Course, and Batch.", "error");
            return;
        }

        if (role === "ORGANIZER" && !/^\d{6}$/.test(clubId)) {
            showAuthMessage("Club ID must be exactly 6 digits (e.g., 104521).", "error");
            return;
        }

        if (password.length < 6) {
            showAuthMessage("Password must be at least 6 characters long.", "error");
            return;
        }

        if (password !== confirm) {
            showAuthMessage("Passwords do not match.", "error");
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Creating account...";

        try {
            const payload = {
                fullName: fullName,
                email: email,
                role: role,
                password: password
            };
            if (role === "STUDENT") {
                payload.rollNo = rollNo;
                payload.course = course;
                payload.batch = batch;
            } else if (role === "ORGANIZER") {
                payload.clubId = clubId;
            }

            const response = await fetch("/api/users/register", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });

            let data = {};
            try {
                data = await response.json();
            } catch (parseErr) {
                data = {};
            }

            if (!response.ok) {
                showAuthMessage(data.message || "Unable to create account.", "error");
                if (data.requiresVerification && signupVerifyWrap && signupVerifyLink) {
                    signupVerifyLink.href = "/verify-otp.html?email=" + encodeURIComponent(data.email || email);
                    signupVerifyWrap.classList.remove("hidden");
                }
                return;
            }

            // Store simulated local OTP details temporarily for the next screen only
            sessionStorage.setItem("pendingOtpInfo", JSON.stringify({
                email: data.email || email,
                deliveryMode: data.deliveryMode || "",
                demoOtp: data.demoOtp || ""
            }));

            window.location.href = "/verify-otp.html?email=" + encodeURIComponent(data.email || email);
        } catch (error) {
            console.error("Signup error:", error);
            showAuthMessage("Unable to create account right now. Please try again.", "error");
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Create Account";
        }
    });
}

// Handle OTP verification and resend page
if (otpForm) {
    const params = new URLSearchParams(window.location.search);
    const otpEmailInput = document.getElementById("otpEmail");
    const otpCodeInput = document.getElementById("otpCode");
    const demoNotice = document.getElementById("demoOtpNotice");
    const resendBtn = document.getElementById("resendOtpBtn");

    function updateDeliveryBanner(deliveryMode, demoOtp) {
        if (!demoNotice) {
            return;
        }
        if (deliveryMode === "SIMULATED_LOCAL" && demoOtp) {
            demoNotice.textContent = "Simulated Local OTP Mode (no SMTP email configured): Demo verification code is "
                + demoOtp + ". It expires in 10 minutes.";
            demoNotice.classList.remove("hidden");
        } else if (deliveryMode === "SMTP_TEST") {
            demoNotice.textContent = "Test SMTP Mode: A 6-digit verification code was sent to your email address.";
            demoNotice.classList.remove("hidden");
        }
    }

    const queryEmail = params.get("email");
    if (queryEmail && otpEmailInput) {
        otpEmailInput.value = queryEmail;
    }

    const pendingRaw = sessionStorage.getItem("pendingOtpInfo");
    if (pendingRaw) {
        try {
            const pending = JSON.parse(pendingRaw);
            if (!otpEmailInput.value && pending.email) {
                otpEmailInput.value = pending.email;
            }
            if (!queryEmail || pending.email.toLowerCase() === queryEmail.toLowerCase()) {
                updateDeliveryBanner(pending.deliveryMode, pending.demoOtp);
            }
        } catch (e) {
            // Ignore malformed storage
        }
    }

    otpForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const email = otpEmailInput.value.trim();
        const otp = otpCodeInput.value.trim();
        const verifyBtn = document.getElementById("verifyOtpBtn");

        verifyBtn.disabled = true;
        verifyBtn.textContent = "Verifying...";

        try {
            const response = await fetch("/api/otp/verify", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email: email, otp: otp })
            });

            const data = await response.json();
            if (!response.ok) {
                showAuthMessage(data.message || "Invalid or expired OTP.", "error");
                return;
            }

            sessionStorage.removeItem("pendingOtpInfo");
            window.location.href = "/login.html?verified=true";
        } catch (error) {
            console.error("OTP verify error:", error);
            showAuthMessage("Unable to verify OTP right now. Please try again.", "error");
        } finally {
            verifyBtn.disabled = false;
            verifyBtn.textContent = "Verify Account";
        }
    });

    if (resendBtn) {
        resendBtn.addEventListener("click", async function () {
            const email = otpEmailInput.value.trim();
            if (!email) {
                showAuthMessage("Please enter your registered email address first.", "error");
                return;
            }

            resendBtn.disabled = true;
            resendBtn.textContent = "Sending...";

            try {
                const response = await fetch("/api/otp/resend", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ email: email })
                });

                const data = await response.json();
                if (!response.ok) {
                    showAuthMessage(data.message || "Unable to send a new OTP.", "error");
                    return;
                }

                showAuthMessage(data.message || "A new verification code was generated.", "success");
                updateDeliveryBanner(data.deliveryMode, data.demoOtp);
            } catch (error) {
                console.error("Resend OTP error:", error);
                showAuthMessage("Unable to resend OTP right now.", "error");
            } finally {
                resendBtn.disabled = false;
                resendBtn.textContent = "Resend OTP";
            }
        });
    }
}

redirectIfLoggedIn();
