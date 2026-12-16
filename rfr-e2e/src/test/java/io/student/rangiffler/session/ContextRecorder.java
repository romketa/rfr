package io.student.rangiffler.session;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Tracing;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.config.Config;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.engine.UniqueId;
import org.opentest4j.TestAbortedException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class ContextRecorder {

  private static final Path TRACES = Path.of("build", "traces");

  private final BrowserContext browserContext;
  private final String directory;
  private final String suffix;

  public ContextRecorder(BrowserContext browserContext) {
    this(browserContext, "", "");
  }

  public ContextRecorder(BrowserContext browserContext, String session, int number) {
    this(browserContext, session, " (session " + number + ")");
  }

  private ContextRecorder(BrowserContext browserContext, String directory, String suffix) {
    this.browserContext = browserContext;
    this.directory = directory;
    this.suffix = suffix;
  }

  public void applyTimeouts() {
    browserContext.setDefaultTimeout(Config.actionTimeoutMs());
    browserContext.setDefaultNavigationTimeout(Config.navigationTimeoutMs());
  }

  public void startTrace() {
    browserContext.tracing().start(
        new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(true));
  }

  public void attachScreenshot(Optional<Throwable> failure, Page page) {
    if (failure.isPresent()) {
      Allure.attachment("Screenshot on failure" + suffix, "image/png",
          new ByteArrayInputStream(
              page.screenshot(new Page.ScreenshotOptions().setFullPage(true))),
          AttachmentOptions.withFileExtension("png"));
    }
  }

  public void stopTrace(ExtensionContext context, Optional<Throwable> failure) {
    Tracing tracing = browserContext.tracing();
    if (failure.filter(e -> !(e instanceof TestAbortedException)).isEmpty()) {
      tracing.stop();
      return;
    }
    Path trace = TRACES.resolve(context.getRequiredTestClass().getName())
        .resolve(context.getRequiredTestMethod().getName())
        .resolve(invocation(context))
        .resolve(directory)
        .resolve("trace.zip");
    try {
      Files.createDirectories(trace.getParent());
      tracing.stop(new Tracing.StopOptions().setPath(trace));
      try (InputStream content = Files.newInputStream(trace)) {
        Allure.attachment("Playwright trace" + suffix, "application/zip", content,
            AttachmentOptions.withFileExtension("zip"));
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Trace " + trace + " is not saved", e);
    }
  }

  private static String invocation(ExtensionContext context) {
    UniqueId.Segment segment = UniqueId.parse(context.getUniqueId()).getLastSegment();
    return segment.getType().equals("test-template-invocation")
        ? "invocation-" + segment.getValue().substring(1)
        : "";
  }
}
