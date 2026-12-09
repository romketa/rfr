package io.student.rangiffler.session;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Tracing;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.config.Config;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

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

  public void attachScreenshot(ExtensionContext context, Page page) {
    if (context.getExecutionException().isPresent()) {
      Allure.attachment("Screenshot on failure" + suffix, "image/png",
          new ByteArrayInputStream(
              page.screenshot(new Page.ScreenshotOptions().setFullPage(true))),
          AttachmentOptions.withFileExtension("png"));
    }
  }

  public void stopTrace(ExtensionContext context) {
    Tracing tracing = browserContext.tracing();
    if (context.getExecutionException()
        .filter(e -> !(e instanceof TestAbortedException))
        .isEmpty()) {
      tracing.stop();
      return;
    }
    Path trace = TRACES.resolve(context.getRequiredTestClass().getName())
        .resolve(context.getRequiredTestMethod().getName())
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
}
