package com.dnestr.base.logs;

import com.dnestr.base.logs.BannerPrinter.Rgb;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BannerPrinterTest {

    private static final Rgb RED = new Rgb(255, 0, 0);
    private static final Rgb BLUE = new Rgb(0, 0, 255);

    @Test
    void render_alignsEveryValueInOneColumnInTheMapsOrder() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("Environment", "stage");
        values.put("Run", "CI");
        values.put("Headless", true);

        List<String> lines = plainLines(BannerPrinter.render("", RED, BLUE, values));

        assertThat(lines).containsExactly("Environment › stage", "Run         › CI", "Headless    › true");
    }

    @Test
    void render_withoutALogo_drawsNoColourGradient() {
        String banner = BannerPrinter.render("", RED, BLUE, Map.of("Run", "CI"));

        assertThat(banner).doesNotContain("\u001B[38;2;");
    }

    @Test
    void render_drawsTheLogoFromTheFirstColourToTheLast() {
        String banner = BannerPrinter.render("ABC", RED, BLUE, Map.of());

        assertThat(banner).contains(
                "\u001B[38;2;255;0;0mA",
                "\u001B[38;2;128;0;128mB",
                "\u001B[38;2;0;0;255mC");
    }

    @Test
    void render_drawsAOneCharacterLogoInTheFirstColour() {
        String banner = BannerPrinter.render("X", RED, BLUE, Map.of());

        assertThat(banner).contains("\u001B[38;2;255;0;0mX").doesNotContain("NaN");
    }

    @Test
    void render_keepsTheLogosWhitespaceAndOnlyColoursVisibleCharacters() {
        String banner = BannerPrinter.render(" A\n B", RED, BLUE, Map.of());

        assertThat(banner).contains(" \u001B[38;2;255;0;0mA\n \u001B[38;2;0;0;255mB");
    }

    @Test
    void render_withNoValuesAndNoLogo_isOnlyBlankLines() {
        assertThat(BannerPrinter.render("", RED, BLUE, Map.of())).isBlank();
    }

    @Test
    void print_writesTheBannerToTheConsole() {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            BannerPrinter.print("LOGO", Map.of("Run", "CI"));
        } finally {
            System.setOut(original);
        }

        String printed = captured.toString(StandardCharsets.UTF_8);
        assertThat(printed).contains("\u001B[38;2;255;230;0mL", "\u001B[38;2;255;120;0mO");
        assertThat(plainLines(printed)).contains("Run › CI");
    }

    @Test
    void readLogo_withNoBannerOnTheClasspath_isEmpty(@TempDir Path classpath) throws IOException {
        try (URLClassLoader loader = loaderOf(classpath)) {
            assertThat(BannerPrinter.readLogo(loader, "banner.txt")).isEmpty();
        }
    }

    @Test
    void readLogo_readsTheBannerAsUtf8(@TempDir Path classpath) throws IOException {
        Files.writeString(classpath.resolve("banner.txt"), "███╗\n╚══╝\n", StandardCharsets.UTF_8);

        try (URLClassLoader loader = loaderOf(classpath)) {
            assertThat(BannerPrinter.readLogo(loader, "banner.txt")).isEqualTo("███╗\n╚══╝\n");
        }
    }

    @Test
    void readLogo_withABannerThatIsNotUtf8_leavesItOut(@TempDir Path classpath) throws IOException {
        Files.write(classpath.resolve("banner.txt"), new byte[]{'A', (byte) 0xC3, (byte) 0x28});

        try (URLClassLoader loader = loaderOf(classpath)) {
            assertThat(BannerPrinter.readLogo(loader, "banner.txt")).isEmpty();
        }
    }

    @Test
    void print_drawsTheClasspathBannerAboveTheValues(@TempDir Path classpath) throws IOException {
        Files.writeString(classpath.resolve("banner.txt"), "AB", StandardCharsets.UTF_8);

        String printed = printedWithClasspath(classpath, () -> BannerPrinter.print(Map.of("Run", "CI")));

        assertThat(printed).contains("\u001B[38;2;255;230;0mA", "\u001B[38;2;255;120;0mB");
        assertThat(plainLines(printed)).containsExactly("AB", "Run › CI");
    }

    @Test
    void print_drawsTheClasspathBannerInTheGivenColours(@TempDir Path classpath) throws IOException {
        Files.writeString(classpath.resolve("banner.txt"), "AB", StandardCharsets.UTF_8);

        String printed = printedWithClasspath(classpath, () -> BannerPrinter.print(RED, BLUE, Map.of("Run", "CI")));

        assertThat(printed).contains("\u001B[38;2;255;0;0mA", "\u001B[38;2;0;0;255mB");
    }

    @Test
    void print_withNoClasspathBanner_printsOnlyTheValues(@TempDir Path classpath) throws IOException {
        String printed = printedWithClasspath(classpath, () -> BannerPrinter.print(Map.of("Run", "CI")));

        assertThat(printed).doesNotContain("\u001B[38;2;");
        assertThat(plainLines(printed)).containsExactly("Run › CI");
    }

    private static URLClassLoader loaderOf(Path classpath) throws IOException {
        return new URLClassLoader(new URL[]{classpath.toUri().toURL()}, null);
    }

    private static String printedWithClasspath(Path classpath, Runnable print) throws IOException {
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        try (URLClassLoader loader = loaderOf(classpath)) {
            thread.setContextClassLoader(loader);
            return printed(print);
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    private static String printed(Runnable print) {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            print.run();
        } finally {
            System.setOut(original);
        }
        return captured.toString(StandardCharsets.UTF_8);
    }

    /** The banner's non-blank lines without ANSI codes or the left indent. */
    private static List<String> plainLines(String banner) {
        return banner.replaceAll("\u001B\\[[0-9;]*m", "").lines()
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
