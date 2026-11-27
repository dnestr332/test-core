package com.dnestr.base.logs;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Prints the run's banner to the console: an optional ASCII-art logo drawn in a colour gradient, then the run's
 * settings as aligned {@code key › value} lines, in the map's order. The logo is a {@code banner.txt} at the root of
 * the suite's classpath ({@code src/main/resources/banner.txt}), or the text handed to {@code print(logo, ...)}:
 * <pre>{@code
 * BannerPrinter.print(Map.of("Environment", "stage", "Headless", "YES"));
 * }</pre>
 */
@Slf4j
@UtilityClass
public class BannerPrinter {

    /** A 24-bit console colour, each channel 0-255. */
    public record Rgb(int red, int green, int blue) {}

    public final Rgb DEFAULT_GRADIENT_FROM = new Rgb(255, 230, 0);
    public final Rgb DEFAULT_GRADIENT_TO = new Rgb(255, 120, 0);

    private final String INDENT = " ".repeat(27);
    private final String BANNER_RESOURCE = "banner.txt";

    /** Draws the classpath's {@code banner.txt} above the values, or the values alone when there is none. */
    public void print(Map<String, ?> values) {
        print(DEFAULT_GRADIENT_FROM, DEFAULT_GRADIENT_TO, values);
    }

    /** {@link #print(Map)} in the gradient from {@code from} to {@code to}. */
    public void print(Rgb from, Rgb to, Map<String, ?> values) {
        print(readLogo(classLoader(), BANNER_RESOURCE), from, to, values);
    }

    public void print(String logo, Map<String, ?> values) {
        print(logo, DEFAULT_GRADIENT_FROM, DEFAULT_GRADIENT_TO, values);
    }

    public void print(String logo, Rgb from, Rgb to, Map<String, ?> values) {
        System.out.print(render(logo, from, to, values));
    }

    /** A banner that can't be read is left out with a warning: it must never stop a run. */
    String readLogo(ClassLoader loader, String resource) {
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) {
                return "";
            }
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(in.readAllBytes()))
                    .toString();
        } catch (CharacterCodingException e) {
            log.warn("{} is not UTF-8 text, so the banner is printed without it", resource);
        } catch (IOException e) {
            log.warn("{} could not be read, so the banner is printed without it: {}", resource, e.getMessage());
        }
        return "";
    }

    /** The context loader sees the suite's own resources when the library is loaded apart from them. */
    private ClassLoader classLoader() {
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        return context != null ? context : BannerPrinter.class.getClassLoader();
    }

    String render(String logo, Rgb from, Rgb to, Map<String, ?> values) {
        StringBuilder banner = new StringBuilder("\n");
        if (!logo.isBlank()) {
            banner.append(gradient(logo, from, to)).append('\n');
        }
        int width = values.keySet().stream().mapToInt(String::length).max().orElse(0);
        values.forEach((key, value) -> banner.append(INDENT)
                .append(LogStyles.GRAY).append(key).repeat(" ", width - key.length()).append(LogStyles.RESET)
                .append(" › ")
                .append(LogStyles.GREEN).append(value).append(LogStyles.RESET)
                .append('\n'));
        return banner.append('\n').toString();
    }

    private String gradient(String logo, Rgb from, Rgb to) {
        long visible = logo.chars().filter(c -> !Character.isWhitespace(c)).count();
        StringBuilder drawn = new StringBuilder();
        int index = 0;
        for (char c : logo.toCharArray()) {
            if (Character.isWhitespace(c)) {
                drawn.append(c);
                continue;
            }
            double progress = visible > 1 ? (double) index++ / (visible - 1) : 0;
            drawn.append("\u001B[38;2;%d;%d;%dm".formatted(
                    channel(from.red(), to.red(), progress),
                    channel(from.green(), to.green(), progress),
                    channel(from.blue(), to.blue(), progress))).append(c);
        }
        return drawn.append(LogStyles.RESET).toString();
    }

    private int channel(int from, int to, double progress) {
        return (int) Math.round(from + (to - from) * progress);
    }
}
