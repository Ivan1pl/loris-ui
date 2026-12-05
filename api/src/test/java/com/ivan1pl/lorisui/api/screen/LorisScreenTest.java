package com.ivan1pl.lorisui.api.screen;

import com.ivan1pl.lorisui.api.backend.ActivationKey;
import com.ivan1pl.lorisui.api.backend.Backend;
import com.ivan1pl.lorisui.api.backend.NavigationAction;
import com.ivan1pl.lorisui.api.component.Component;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

class LorisScreenTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final BundleKeyResolver RESOLVER = (key, _) -> key;

    @Test
    void shouldRethrowLayoutFailureOnRender() {
        RuntimeException failure = new RuntimeException("layout failed");
        TestScreen screen = new TestScreen(() -> {
            throw failure;
        });

        IllegalStateException thrown = renderUntilThrows(screen);

        Assertions.assertSame(failure, thrown.getCause());
    }

    @Test
    void shouldRunLayoutOnDaemonThread() throws Exception {
        CompletableFuture<Boolean> daemon = new CompletableFuture<>();
        TestScreen screen = new TestScreen(() -> {
            daemon.complete(Thread.currentThread().isDaemon());
            return List.of();
        });

        screen.render(new RecordingBackend(), 100, 100, RESOLVER);

        Assertions.assertTrue(daemon.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
    }

    @Test
    void shouldRenderNewContentWhenAsyncLayoutCompletes() {
        List<Component> content = List.of(new Component() {});
        CountDownLatch firstRenderDone = new CountDownLatch(1);
        TestScreen screen = new TestScreen(() -> {
            awaitUninterruptibly(firstRenderDone);
            return content;
        });
        RecordingBackend backend = new RecordingBackend();

        screen.render(backend, 100, 100, RESOLVER);
        firstRenderDone.countDown();
        renderUntilRendered(screen, backend, content);

        Assertions.assertEquals(List.of(), backend.rendered.getFirst());
        Assertions.assertEquals(content, backend.lastRendered());
    }

    @Test
    void shouldRethrowLayoutFailureExactlyOnceAndKeepPreviousContent() {
        List<Component> content = List.of(new Component() {});
        RuntimeException failure = new RuntimeException("second layout failed");
        AtomicInteger layoutCalls = new AtomicInteger();
        TestScreen screen = new TestScreen(() -> {
            if (layoutCalls.getAndIncrement() == 0) {
                return content;
            }
            throw failure;
        });
        RecordingBackend backend = new RecordingBackend();
        renderUntilRendered(screen, backend, content);

        screen.setLayoutNeedsUpdate(true);
        IllegalStateException thrown = renderUntilThrows(screen, backend);
        backend.rendered.clear();
        screen.render(backend, 100, 100, RESOLVER);

        Assertions.assertSame(failure, thrown.getCause());
        Assertions.assertEquals(List.of(content), backend.rendered);
        Assertions.assertEquals(2, layoutCalls.get());
    }

    @Test
    void shouldThrowWithNullPointerCauseWhenLayoutReturnsNull() {
        TestScreen screen = new TestScreen(() -> null);

        IllegalStateException thrown = renderUntilThrows(screen);

        Assertions.assertInstanceOf(NullPointerException.class, thrown.getCause());
    }

    @Test
    void shouldRunLayoutOnThreadNamedLorisuiLayout() throws Exception {
        CompletableFuture<String> threadName = new CompletableFuture<>();
        TestScreen screen = new TestScreen(() -> {
            threadName.complete(Thread.currentThread().getName());
            return List.of();
        });

        screen.render(new RecordingBackend(), 100, 100, RESOLVER);

        Assertions.assertEquals("lorisui-layout", threadName.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS));
    }

    @Test
    void shouldCompleteLayoutRequestedAfterShutdownOnDaemonLayoutThread() throws Exception {
        CompletableFuture<Thread> before = new CompletableFuture<>();
        new TestScreen(() -> {
            before.complete(Thread.currentThread());
            return List.of();
        }).render(new RecordingBackend(), 100, 100, RESOLVER);
        before.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        LorisScreen.shutdownLayoutUpdates();
        CompletableFuture<Thread> after = new CompletableFuture<>();
        List<Component> content = List.of(new Component() {});
        TestScreen screen = new TestScreen(() -> {
            after.complete(Thread.currentThread());
            return content;
        });

        renderUntilRendered(screen, new RecordingBackend(), content);

        Thread layoutThread = after.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        Assertions.assertEquals("lorisui-layout", layoutThread.getName());
        Assertions.assertTrue(layoutThread.isDaemon());
    }

    @Test
    void shouldTerminateLayoutThreadAfterShutdown() throws Exception {
        CompletableFuture<Thread> layoutThread = new CompletableFuture<>();
        new TestScreen(() -> {
            layoutThread.complete(Thread.currentThread());
            return List.of();
        }).render(new RecordingBackend(), 100, 100, RESOLVER);
        Thread thread = layoutThread.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);

        LorisScreen.shutdownLayoutUpdates();

        Assertions.assertTrue(thread.join(TIMEOUT), "layout thread did not terminate within " + TIMEOUT);
    }

    @Test
    void shouldIgnoreRepeatedShutdownWithNothingRunning() {
        LorisScreen.shutdownLayoutUpdates();

        Assertions.assertDoesNotThrow(LorisScreen::shutdownLayoutUpdates);
        List<Component> content = List.of(new Component() {});
        renderUntilRendered(new TestScreen(() -> content), new RecordingBackend(), content);
    }

    private static void awaitUninterruptibly(CountDownLatch latch) {
        try {
            if (!latch.await(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new IllegalStateException("latch not released within " + TIMEOUT);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static IllegalStateException renderUntilThrows(TestScreen screen) {
        return renderUntilThrows(screen, new RecordingBackend());
    }

    private static IllegalStateException renderUntilThrows(TestScreen screen, RecordingBackend backend) {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            try {
                screen.render(backend, 100, 100, RESOLVER);
            } catch (IllegalStateException e) {
                return e;
            }
            Thread.onSpinWait();
        }
        return Assertions.fail("render() did not surface the layout failure within " + TIMEOUT);
    }

    private static void renderUntilRendered(TestScreen screen, RecordingBackend backend, List<Component> expected) {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            screen.render(backend, 100, 100, RESOLVER);
            if (expected.equals(backend.lastRendered())) {
                return;
            }
            Thread.onSpinWait();
        }
        Assertions.fail("render() did not render the layout result within " + TIMEOUT);
    }

    private static final class TestScreen extends LorisScreen {
        private final Supplier<List<Component>> layout;

        private TestScreen(Supplier<List<Component>> layout) {
            this.layout = layout;
        }

        @Override
        public void onStartScreen() {}

        @Override
        public void onEndScreen() {}

        @Override
        protected List<Component> layout() {
            return layout.get();
        }
    }

    private static final class RecordingBackend implements Backend {
        private final List<List<Component>> rendered = Collections.synchronizedList(new ArrayList<>());
        private ActivationKey activationKey = ActivationKey.ENTER;
        private boolean keyboardNavigationEnabled = true;
        private float displayScale = 1f;

        @Override
        public void render(int w, int h, List<Component> components, BundleKeyResolver bundleKeyResolver) {
            rendered.add(components);
        }

        @Override
        public float getDisplayScale() {
            return displayScale;
        }

        @Override
        public void setDisplayScale(float scale) {
            displayScale = scale;
        }

        @Override
        public ActivationKey getActivationKey() {
            return activationKey;
        }

        @Override
        public void setActivationKey(ActivationKey activationKey) {
            this.activationKey = activationKey;
        }

        @Override
        public boolean isKeyboardNavigationEnabled() {
            return keyboardNavigationEnabled;
        }

        @Override
        public void setKeyboardNavigationEnabled(boolean enabled) {
            keyboardNavigationEnabled = enabled;
        }

        @Override
        public void performNavigationAction(NavigationAction action) {}

        private List<Component> lastRendered() {
            return rendered.getLast();
        }
    }
}
