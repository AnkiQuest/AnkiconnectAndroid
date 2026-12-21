// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.ankiconnectandroid.flashcard_app;

import java.util.function.Supplier;

/** Provider selection for a request, independent of Android so it can be tested. */
public final class FlashcardAppRequest {
    private final Supplier<FlashcardApp> current;

    public FlashcardAppRequest(Supplier<FlashcardApp> current) {
        this.current = current;
    }

    public FlashcardApp require() {
        return current.get();
    }

    public FlashcardApp requireForMutation() {
        return require();
    }
}
