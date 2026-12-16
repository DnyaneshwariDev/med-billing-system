(function () {
    "use strict";

    function makeClickTargetsKeyboardAccessible(root) {
        const candidates = [];
        if (root instanceof Element && root.matches("div[onclick], span[onclick]")) {
            candidates.push(root);
        }
        if (root.querySelectorAll) {
            candidates.push(...root.querySelectorAll("div[onclick], span[onclick]"));
        }

        candidates.forEach(function (element) {
            if (element.dataset.keyboardClickable === "true") return;
            const role = element.getAttribute("role");
            if (role && role !== "button") return;
            if (!element.hasAttribute("tabindex")) element.tabIndex = 0;
            element.setAttribute("role", "button");
            element.dataset.keyboardClickable = "true";
            if (!element.hasAttribute("aria-label")) {
                const label = element.textContent.trim().replace(/\s+/g, " ");
                if (label) element.setAttribute("aria-label", label);
            }
        });
    }

    function initialize() {
        makeClickTargetsKeyboardAccessible(document);

        const mainTarget = document.querySelector("main, [role='main'], .signup-container, .container, .content")
            || document.body;
        if (!mainTarget.id) mainTarget.id = "keyboard-main-content";
        if (!mainTarget.hasAttribute("tabindex")) mainTarget.tabIndex = -1;

        const skipLink = document.createElement("a");
        skipLink.className = "keyboard-skip-link";
        skipLink.href = "#" + mainTarget.id;
        skipLink.textContent = "Skip to main content";
        skipLink.addEventListener("click", function (event) {
            event.preventDefault();
            mainTarget.focus();
            history.replaceState(null, "", "#" + mainTarget.id);
        });
        document.body.insertBefore(skipLink, document.body.firstChild);

        document.addEventListener("keydown", function (event) {
            const target = event.target;
            if (!(target instanceof Element)) return;

            if (target.matches("[role='button']:not(button):not(a)")
                    && (event.key === "Enter" || event.key === " ")) {
                event.preventDefault();
                target.click();
                return;
            }

            const modal = document.querySelector("[role='dialog'][aria-modal='true']:not([aria-hidden='true'])");
            if (!modal || !modal.getClientRects().length) return;
            const isNativeDialog = typeof HTMLDialogElement !== "undefined" && modal instanceof HTMLDialogElement;

            if (event.key === "Escape" && !isNativeDialog) {
                const closeButton = modal.querySelector("[data-dialog-close], .close-btn");
                if (closeButton) {
                    event.preventDefault();
                    closeButton.click();
                }
                return;
            }

            if (event.key !== "Tab" || isNativeDialog) return;
            const focusable = Array.from(modal.querySelectorAll(
                "a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex='-1'])"
            )).filter(function (element) {
                return element.getClientRects().length > 0 && element.getAttribute("aria-hidden") !== "true";
            });
            if (!focusable.length) {
                event.preventDefault();
                modal.focus();
                return;
            }

            const first = focusable[0];
            const last = focusable[focusable.length - 1];
            if (event.shiftKey && (document.activeElement === first || !modal.contains(document.activeElement))) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && (document.activeElement === last || !modal.contains(document.activeElement))) {
                event.preventDefault();
                first.focus();
            }
        });

        new MutationObserver(function (records) {
            records.forEach(function (record) {
                record.addedNodes.forEach(makeClickTargetsKeyboardAccessible);
            });
        }).observe(document.body, { childList: true, subtree: true });
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", initialize, { once: true });
    } else {
        initialize();
    }
}());
