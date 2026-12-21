// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.ankiconnectandroid.flashcard_app;

import java.util.function.Supplier;

/** One HTTP request's selected provider. Recheck trust before each use, but never follow a change. */
public final class FlashcardAppRequest {
    private final Supplier<FlashcardApp> current;
    private FlashcardApp selected;
    private boolean invalidated;
    private boolean mutationAttempted;

    public FlashcardAppRequest(Supplier<FlashcardApp> current) {
        this.current = current;
    }

    public FlashcardApp require() {
        if (invalidated) {
            throw changed(null);
        }
        FlashcardApp app;
        try {
            app = current.get();
        } catch (IllegalStateException e) {
            if (selected == null) {
                throw e;
            }
            throw changed(e);
        }
        if (selected == null) {
            selected = app;
        } else if (selected != app) {
            throw changed(null);
        }
        return selected;
    }

    /** Mark a mutation before sending it: a provider failure may leave its outcome unknown. */
    public FlashcardApp requireForMutation() {
        FlashcardApp app = require();
        mutationAttempted = true;
        return app;
    }

    private IllegalStateException changed(Throwable cause) {
        invalidated = true;
        String outcome = mutationAttempted
                ? "Earlier collection mutations may already have been applied; no further mutation was sent."
                : "No collection mutation was sent.";
        return new IllegalStateException("Flashcard app changed or is no longer ready during this request. " + outcome, cause);
    }
}
