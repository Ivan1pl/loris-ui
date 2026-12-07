package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.component.style.TextInputStyle;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

class NumberInputTest {
    @Test
    void shouldReturnDecimalValueOrEmptyWhenGetterYieldsNull() {
        AtomicReference<Integer> value = new AtomicReference<>();
        NumberInput numberInput = NumberInput.builder()
                .value(value::get, value::set)
                .build();

        value.set(1234567890);
        Assertions.assertEquals("1234567890", numberInput.getValue());
        value.set(-987654321);
        Assertions.assertEquals("-987654321", numberInput.getValue());
        value.set(Integer.MIN_VALUE);
        Assertions.assertEquals("-2147483648", numberInput.getValue());
        value.set(Integer.MAX_VALUE);
        Assertions.assertEquals("2147483647", numberInput.getValue());
        value.set(null);
        Assertions.assertEquals("", numberInput.getValue());
    }

    @Test
    void shouldClampInputToDefaultAndCustomBounds() {
        Consumer<Integer> defaultSetter = mockSetter();
        NumberInput defaultBounds = NumberInput.builder()
                .value(() -> 0, defaultSetter)
                .build();
        Consumer<Integer> customSetter = mockSetter();
        NumberInput customBounds = NumberInput.builder()
                .minValue(10)
                .maxValue(99)
                .value(() -> 10, customSetter)
                .build();

        defaultBounds.validateInput("-5");
        defaultBounds.validateInput("2147483647");
        defaultBounds.validateInput("42");
        customBounds.validateInput("5");
        customBounds.validateInput("150");
        customBounds.validateInput("42");

        Mockito.verify(defaultSetter).accept(0);
        Mockito.verify(defaultSetter).accept(Integer.MAX_VALUE);
        Mockito.verify(defaultSetter).accept(42);
        Mockito.verify(customSetter).accept(10);
        Mockito.verify(customSetter).accept(99);
        Mockito.verify(customSetter).accept(42);
    }

    @Test
    void shouldIgnoreNonNumericInput() {
        Consumer<Integer> setter = mockSetter();
        NumberInput numberInput = NumberInput.builder()
                .value(() -> 0, setter)
                .build();

        numberInput.validateInput("abc");
        numberInput.validateInput("12a");
        numberInput.validateInput("");

        Mockito.verifyNoInteractions(setter);
    }

    @Test
    void shouldRejectMissingValueBinding() {
        Consumer<Integer> setter = mockSetter();
        NumberInput.Builder builder = NumberInput.builder();

        Assertions.assertAll(
                () -> assertNullPointer("getter", () -> builder.value((Supplier<Integer>) null, setter)),
                () -> assertNullPointer("setter", () -> builder.value(() -> 0, null)),
                () -> assertNullPointer("valueGetter", () -> NumberInput.builder().build()));
    }

    @Test
    void shouldClampToDynamicBoundsReadWhenInputValidated() {
        AtomicReference<Integer> min = new AtomicReference<>(0);
        AtomicReference<Integer> max = new AtomicReference<>(10);
        Consumer<Integer> setter = mockSetter();
        NumberInput numberInput = NumberInput.builder()
                .minValue(min::get)
                .maxValue(max::get)
                .value(() -> 0, setter)
                .build();

        numberInput.validateInput("50");
        max.set(20);
        min.set(5);
        numberInput.validateInput("50");
        numberInput.validateInput("1");

        Mockito.verify(setter).accept(10);
        Mockito.verify(setter).accept(20);
        Mockito.verify(setter).accept(5);
    }

    @Test
    void shouldRejectNullBoundsStyleEditAndSubmitActionAtSetter() {
        NumberInput.Builder builder = NumberInput.builder();

        Assertions.assertAll(
                () -> assertNullPointer("minValue", () -> builder.minValue((Supplier<Integer>) null)),
                () -> assertNullPointer("maxValue", () -> builder.maxValue((Supplier<Integer>) null)),
                () -> assertNullPointer("style", () -> builder.style(null)),
                () -> assertNullPointer("editAction", () -> builder.editAction(null)),
                () -> assertNullPointer("submitAction", () -> builder.submitAction(null)));
    }

    @Test
    void shouldDefaultToEnabledAndEvaluateEnabledSupplierOnEachCall() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        NumberInput defaultInput = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .build();
        NumberInput constantInput = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .enabled(false)
                .build();
        NumberInput dynamicInput = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .enabled(enabled::get)
                .build();

        boolean dynamicBefore = dynamicInput.isEnabled();
        enabled.set(false);

        Assertions.assertAll(
                () -> Assertions.assertTrue(defaultInput.isEnabled()),
                () -> Assertions.assertFalse(constantInput.isEnabled()),
                () -> Assertions.assertTrue(dynamicBefore),
                () -> Assertions.assertFalse(dynamicInput.isEnabled()),
                () -> assertNullPointer("enabled", () -> NumberInput.builder().enabled((Supplier<Boolean>) null)));
    }

    @Test
    void shouldReturnDisabledStyleOrNullWhenUnset() {
        TextInputStyle disabledStyle = TextInputStyle.builder().build();
        NumberInput defaultInput = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .build();
        NumberInput styledInput = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .disabledStyle(disabledStyle)
                .build();
        NumberInput resetInput = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .disabledStyle(disabledStyle)
                .disabledStyle(null)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertNull(defaultInput.getDisabledStyle()),
                () -> Assertions.assertSame(disabledStyle, styledInput.getDisabledStyle()),
                () -> Assertions.assertNull(resetInput.getDisabledStyle()));
    }

    @Test
    void shouldRunFocusActionWhileDisabledWithoutChangingFocus() {
        Focusable.FocusAction focusAction = Mockito.mock(Focusable.FocusAction.class);
        Focusable component = NumberInput.builder().value(() -> 0, mockSetter())
                .enabled(false)
                .focusAction(focusAction)
                .build();

        component.focusChanged(true);
        component.focusChanged(false);

        Assertions.assertFalse(component.isFocused());
        InOrder inOrder = Mockito.inOrder(focusAction);
        inOrder.verify(focusAction).focusChanged(true);
        inOrder.verify(focusAction).focusChanged(false);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void shouldRejectNullFocusActionAndDoNothingOnFocusByDefault() {
        NumberInput.Builder builder = NumberInput.builder().value(() -> 0, mockSetter());

        assertNullPointer("focusAction", () -> builder.focusAction(null));
        Focusable component = builder.build();
        Assertions.assertDoesNotThrow(() -> component.focusChanged(true));
        Assertions.assertDoesNotThrow(() -> component.focusChanged(false));
    }

    @Test
    void shouldDelegateFocusStateToItsHolder() {
        Focusable input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .build();

        input.setFocused(true);
        long before = System.nanoTime();
        input.setRequestsFocus(true);
        long after = System.nanoTime();
        long stamp = input.getFocusRequestTime();
        boolean requested = input.requestsFocus();
        input.setRequestsFocus(false);

        Assertions.assertAll(
                () -> Assertions.assertTrue(input.isFocused()),
                () -> Assertions.assertTrue(requested),
                () -> Assertions.assertTrue(stamp - before >= 0 && after - stamp >= 0),
                () -> Assertions.assertFalse(input.requestsFocus()),
                () -> Assertions.assertEquals(stamp, input.getFocusRequestTime()));
    }

    @Test
    void shouldRunEditActionWithTextWhenEditedWhileEnabled() {
        NumberInput.EditAction action = Mockito.mock(NumberInput.EditAction.class);
        Consumer<Integer> setter = mockSetter();
        NumberInput input = NumberInput.builder()
                .value(() -> 0, setter)
                .editAction(action)
                .build();

        input.edit("-");

        Mockito.verify(action, Mockito.times(1)).edit("-");
        Mockito.verifyNoInteractions(setter);
    }

    @Test
    void shouldReadEnabledSupplierWhenEdited() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        NumberInput.EditAction action = Mockito.mock(NumberInput.EditAction.class);
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .enabled(enabled::get)
                .editAction(action)
                .build();

        input.edit("1");
        enabled.set(false);
        input.edit("2");

        Mockito.verify(action, Mockito.times(1)).edit("1");
        Mockito.verifyNoMoreInteractions(action);
    }

    @Test
    void shouldRejectNullTextWhenEditedAlsoWhileDisabled() {
        NumberInput.EditAction action = Mockito.mock(NumberInput.EditAction.class);
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .enabled(false)
                .editAction(action)
                .build();

        assertNullPointer("text", () -> input.edit(null));
        Mockito.verifyNoInteractions(action);
    }

    @Test
    void shouldDoNothingWhenEditedWithDefaultAction() {
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .build();

        Assertions.assertDoesNotThrow(() -> input.edit("1"));
    }

    @Test
    void shouldRunSubmitActionWhenSubmittedWhileEnabled() {
        Runnable action = Mockito.mock(Runnable.class);
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .submitAction(action)
                .build();

        input.submit();

        Mockito.verify(action, Mockito.times(1)).run();
    }

    @Test
    void shouldNotRunSubmitActionWhenSubmittedWhileDisabled() {
        Runnable action = Mockito.mock(Runnable.class);
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .enabled(false)
                .submitAction(action)
                .build();

        input.submit();

        Mockito.verifyNoInteractions(action);
    }

    @Test
    void shouldReadEnabledSupplierWhenSubmitted() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        Runnable action = Mockito.mock(Runnable.class);
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .enabled(enabled::get)
                .submitAction(action)
                .build();

        input.submit();
        enabled.set(false);
        input.submit();

        Mockito.verify(action, Mockito.times(1)).run();
    }

    @Test
    void shouldDoNothingWhenSubmittedWithDefaultAction() {
        NumberInput input = NumberInput.builder()
                .value(() -> 0, mockSetter())
                .build();

        Assertions.assertDoesNotThrow(input::submit);
    }

    @SuppressWarnings("unchecked")
    private static Consumer<Integer> mockSetter() {
        return Mockito.mock(Consumer.class);
    }

    private static void assertNullPointer(String expectedMessage, Executable executable) {
        Assertions.assertEquals(expectedMessage,
                Assertions.assertThrows(NullPointerException.class, executable).getMessage());
    }
}
