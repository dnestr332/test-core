package com.dnestr.base.logs;

import com.dnestr.base.logs.BannerPrinter.Rgb;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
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

    /** The banner's non-blank lines without ANSI codes or the left indent. */
    private static List<String> plainLines(String banner) {
        return banner.replaceAll("\u001B\\[[0-9;]*m", "").lines()
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
