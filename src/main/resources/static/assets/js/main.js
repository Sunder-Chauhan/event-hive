
// EventHive Mobile Navigation

const menuToggle = document.getElementById("menuToggle");
const navLinks = document.getElementById("navLinks");
const navButtons = document.querySelector(".nav-buttons");

if (menuToggle) {

    menuToggle.addEventListener("click", function () {

        navLinks.classList.toggle("show");
        navButtons.classList.toggle("show");

    });

}


// Close mobile menu after selecting a navigation link

document.querySelectorAll(".nav-links a").forEach(function(link) {

    link.addEventListener("click", function() {

        navLinks.classList.remove("show");
        navButtons.classList.remove("show");

    });

});
