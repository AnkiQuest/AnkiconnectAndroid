// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.ankiconnectandroid.flashcard_app;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FlashcardAppRequestTest {
    private static final FlashcardApp A = FlashcardApp.ANKIDROID;
    private static final FlashcardApp B = FlashcardApp.ANKIQUEST;

    @Test
    public void switchAfterMetadataReadDoesNotWriteToReplacement() {
        Fixture f = new Fixture();
        FlashcardAppRequest request = f.request();
        equal(A, request.require());
        f.select(B);

        rejects(() -> f.mutate(request), "No collection mutation was sent");
        equal(Collections.emptyList(), f.mutations);
    }

    @Test
    public void switchBetweenMediaGrantAndInsertDoesNotWriteToReplacement() {
        Fixture f = new Fixture();
        FlashcardAppRequest request = f.request();
        equal(A.packageName, request.require().packageName);
        f.select(B);

        rejects(() -> f.mutate(request), "No collection mutation was sent");
        equal(Collections.emptyList(), f.mutations);
    }

    @Test
    public void switchAfterEarlierMutationReportsPossiblePartialWork() {
        Fixture f = new Fixture();
        FlashcardAppRequest request = f.request();
        f.mutate(request);
        f.select(B);

        rejects(() -> f.mutate(request), "Earlier collection mutations may already have been applied");
        equal(Collections.singletonList(A), f.mutations);
    }

    @Test
    public void automaticFallbackDoesNotRedirectMutation() {
        Fixture f = new Fixture();
        f.select(B);
        FlashcardAppRequest request = f.request();
        equal(B, request.require());
        f.apps.uninstall(B.packageName, B.authority);

        rejects(() -> f.mutate(request), "No collection mutation was sent");
        equal(Collections.emptyList(), f.mutations);
    }

    @Test
    public void providerBecomingUnavailableAfterReadStopsRequest() {
        Fixture f = new Fixture();
        FlashcardAppRequest request = f.request();
        equal(A, request.require());
        f.apps.uninstall(A.packageName, A.authority);

        rejects(() -> f.mutate(request), "No collection mutation was sent");
        equal(Collections.emptyList(), f.mutations);
    }

    @Test
    public void sameProviderCanFinishAndNextRequestCanUseNewSelection() {
        Fixture f = new Fixture();
        FlashcardAppRequest first = f.request();
        equal(A, first.require());
        f.mutate(first);
        f.mutate(first);
        f.select(B);
        FlashcardAppRequest second = f.request();
        equal(B, second.require());
        f.mutate(second);

        equal(List.of(A, A, B), f.mutations);
    }

    @Test
    public void rejectedRequestCannotResumeAfterSwitchingBack() {
        Fixture f = new Fixture();
        FlashcardAppRequest request = f.request();
        equal(A, request.require());
        f.select(B);
        rejects(() -> f.mutate(request), "No collection mutation was sent");
        f.select(A);

        rejects(() -> f.mutate(request), "No collection mutation was sent");
        equal(Collections.emptyList(), f.mutations);
    }

    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void rejects(Runnable block, String message) {
        try {
            block.run();
        } catch (IllegalStateException e) {
            if (e.getMessage() != null && e.getMessage().contains(message)) {
                return;
            }
            throw new AssertionError("Unexpected error: " + e.getMessage(), e);
        }
        throw new AssertionError("Provider selection changed but the operation did not stop");
    }

    private static final class Fixture {
        final FakeInstalledApps apps = new FakeInstalledApps();
        final FakePins pins = new FakePins();
        final FlashcardAppResolver resolver = new FlashcardAppResolver(apps, pins, AppBuild.RELEASE);
        final List<FlashcardApp> mutations = new ArrayList<>();

        Fixture() {
            apps.install(A.packageName, A.authority, AnkiDroidCheck.RELEASE_CERT_SHA256);
            apps.install(B.packageName, B.authority, "bb");
        }

        FlashcardAppRequest request() {
            return new FlashcardAppRequest(() -> {
                FlashcardAppResolver.Resolution result = resolver.resolve();
                if (result.state != FlashcardAppResolver.State.READY) {
                    throw new IllegalStateException("No trusted flashcard app is ready");
                }
                return result.app;
            });
        }

        void select(FlashcardApp app) {
            equal(true, resolver.choose(app));
        }

        void mutate(FlashcardAppRequest request) {
            // The same lookup made before an Android content provider mutation.
            mutations.add(request.requireForMutation());
        }
    }

    private static final class FakePins implements PinStore {
        private Pin pin;

        @Override public Pin load() { return pin; }
        @Override public void save(Pin pin) { this.pin = pin; }
        @Override public void clear() { pin = null; }
    }
}
